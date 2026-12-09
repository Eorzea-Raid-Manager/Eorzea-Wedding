package com.eorzeawedding.member;

import com.eorzeawedding.auth.EmailVerificationGuard;
import com.eorzeawedding.common.ApiException;
import com.eorzeawedding.member.MemberDtos.AcceptResult;
import com.eorzeawedding.member.MemberDtos.InviteCreated;
import com.eorzeawedding.member.MemberDtos.InvitePreview;
import com.eorzeawedding.member.MemberDtos.InviteRequest;
import com.eorzeawedding.member.MemberDtos.MemberResponse;
import com.eorzeawedding.member.MemberDtos.PendingInvite;
import com.eorzeawedding.user.User;
import com.eorzeawedding.user.UserRepository;
import com.eorzeawedding.wedding.Permission;
import com.eorzeawedding.wedding.Wedding;
import com.eorzeawedding.wedding.WeddingAccess;
import com.eorzeawedding.wedding.WeddingMember;
import com.eorzeawedding.wedding.WeddingMemberRepository;
import com.eorzeawedding.wedding.WeddingRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {

    /** 웨딩 하나에 함께할 수 있는 사람 수(만든 사람 포함). 아직 쓰지 않은 초대도 자리를 차지한다. */
    static final int MAX_MEMBERS = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final WeddingRepository weddings;
    private final WeddingMemberRepository members;
    private final WeddingInviteRepository invites;
    private final UserRepository users;
    private final WeddingAccess access;
    private final Duration inviteTtl;
    private final EmailVerificationGuard verification;

    public MemberService(WeddingRepository weddings, WeddingMemberRepository members,
                         WeddingInviteRepository invites, UserRepository users, WeddingAccess access,
                         EmailVerificationGuard verification,
                         @Value("${app.invite.ttl:7d}") Duration inviteTtl) {
        this.verification = verification;
        this.weddings = weddings;
        this.members = members;
        this.invites = invites;
        this.users = users;
        this.access = access;
        this.inviteTtl = inviteTtl;
    }

    /* ---------- 초대 링크 (만든 사람만) ---------- */

    @Transactional
    public InviteCreated createInvite(Long userId, Long weddingId, InviteRequest req) {
        access.require(userId, weddingId, Permission.MANAGE);
        verification.require(userId);
        Instant now = Instant.now();
        if (members.countByWeddingId(weddingId) + invites.countPending(weddingId, now) >= MAX_MEMBERS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "member_limit",
                    "함께할 수 있는 사람은 최대 " + MAX_MEMBERS + "명입니다. 쓰지 않은 초대 링크를 취소하거나 멤버를 내보내 주세요.");
        }
        String token = newToken();
        WeddingInvite invite = invites.save(new WeddingInvite(weddingId, hash(token), req.role(), req.permission(),
                userId, now.plus(inviteTtl)));
        return new InviteCreated(invite.getId(), token, invite.getRole(), invite.getPermission(),
                invite.getExpiresAt());
    }

    @Transactional(readOnly = true)
    public List<PendingInvite> listInvites(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.MANAGE);
        return invites.findPending(weddingId, Instant.now()).stream().map(PendingInvite::of).toList();
    }

    @Transactional
    public void revokeInvite(Long userId, Long weddingId, Long inviteId) {
        access.require(userId, weddingId, Permission.MANAGE);
        WeddingInvite invite = invites.findById(inviteId)
                .filter(i -> i.getWeddingId().equals(weddingId))
                .orElseThrow(WeddingAccess::notFound);
        invites.delete(invite);
    }

    /* ---------- 링크를 연 사람 ---------- */

    @Transactional(readOnly = true)
    public InvitePreview preview(Long userId, String token) {
        WeddingInvite invite = usable(token);
        Wedding wedding = weddings.findById(invite.getWeddingId()).orElseThrow(MemberService::invalidInvite);
        boolean already = members.findByWeddingIdAndUserId(wedding.getId(), userId).isPresent();
        // 만든 사람이 탈퇴했으면 값이 비어 있다.
        String inviter = invite.getCreatedBy() == null ? ""
                : users.findById(invite.getCreatedBy()).map(User::displayName).orElse("");
        return new InvitePreview(wedding.getTitle(), inviter, invite.getRole(), invite.getPermission(), already,
                already ? wedding.getId() : null);
    }

    @Transactional
    public AcceptResult accept(Long userId, String token) {
        WeddingInvite invite = usable(token);
        Long weddingId = invite.getWeddingId();
        // 이미 멤버라면 링크를 쓰지 않고 그대로 둔다. (다른 사람에게 줄 링크를 낭비하지 않도록)
        if (members.findByWeddingIdAndUserId(weddingId, userId).isPresent()) {
            return new AcceptResult(weddingId, true);
        }
        if (members.countByWeddingId(weddingId) >= MAX_MEMBERS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "member_limit", "이 웨딩은 더 이상 사람을 받을 수 없습니다.");
        }
        if (invites.consume(invite.getId(), userId, Instant.now()) == 0) {
            throw invalidInvite();
        }
        members.save(new WeddingMember(weddingId, userId, invite.getRole(), Permission.of(invite.getPermission())));
        return new AcceptResult(weddingId, false);
    }

    /* ---------- 멤버 ---------- */

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(Long userId, Long weddingId) {
        access.require(userId, weddingId, Permission.READ);
        List<WeddingMember> list = members.findAllByWeddingIdOrderByIdAsc(weddingId);
        Map<Long, String> names = users.findAllById(list.stream().map(WeddingMember::getUserId).toList()).stream()
                .collect(Collectors.toMap(User::getId, User::displayName, (a, b) -> a));
        return list.stream()
                .map(m -> new MemberResponse(m.getUserId(), names.getOrDefault(m.getUserId(), ""), m.getRole(),
                        m.getPermission().value(), m.getUserId().equals(userId)))
                .toList();
    }

    @Transactional
    public MemberResponse changePermission(Long userId, Long weddingId, Long targetId, String permission) {
        access.require(userId, weddingId, Permission.MANAGE);
        WeddingMember target = members.findByWeddingIdAndUserId(weddingId, targetId)
                .orElseThrow(WeddingAccess::notFound);
        if (target.isOwner()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "owner_fixed", "만든 사람의 권한은 바꿀 수 없습니다.");
        }
        target.changePermission(Permission.of(permission));
        String nickname = users.findById(targetId).map(User::displayName).orElse("");
        return new MemberResponse(targetId, nickname, target.getRole(), target.getPermission().value(),
                targetId.equals(userId));
    }

    /** 자기 자신이면 '나가기', 다른 사람이면 '내보내기'. 만든 사람은 어느 쪽도 할 수 없다. */
    @Transactional
    public void remove(Long userId, Long weddingId, Long targetId) {
        WeddingMember me = access.require(userId, weddingId, Permission.READ);
        WeddingMember target;
        if (targetId.equals(userId)) {
            target = me;
        } else {
            access.require(userId, weddingId, Permission.MANAGE);
            target = members.findByWeddingIdAndUserId(weddingId, targetId).orElseThrow(WeddingAccess::notFound);
        }
        if (target.isOwner()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "owner_fixed",
                    "웨딩을 만든 사람은 나갈 수 없습니다. 웨딩을 삭제해 주세요.");
        }
        members.delete(target);
    }

    /* ---------- 내부 ---------- */

    private WeddingInvite usable(String token) {
        Optional<WeddingInvite> found = invites.findUsable(hash(token), Instant.now());
        return found.orElseThrow(MemberService::invalidInvite);
    }

    private static ApiException invalidInvite() {
        return new ApiException(HttpStatus.NOT_FOUND, "invite_invalid", "초대 링크가 올바르지 않거나 만료되었습니다.");
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
