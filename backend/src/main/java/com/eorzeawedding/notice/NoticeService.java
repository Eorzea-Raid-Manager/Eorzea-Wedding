package com.eorzeawedding.notice;

import com.eorzeawedding.admin.AdminAction;
import com.eorzeawedding.admin.AdminActionRepository;
import com.eorzeawedding.admin.AdminGuard;
import com.eorzeawedding.notice.NoticeDtos.NoticeRequest;
import com.eorzeawedding.notice.NoticeDtos.NoticeSummary;
import com.eorzeawedding.notice.NoticeDtos.NoticeView;
import com.eorzeawedding.wedding.WeddingAccess;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 공지. 읽기는 누구나, 쓰기는 운영자만. 운영 기록에는 번호와 종류만 남긴다. */
@Service
public class NoticeService {

    private final NoticeRepository notices;
    private final AdminGuard guard;
    private final AdminActionRepository actions;

    public NoticeService(NoticeRepository notices, AdminGuard guard, AdminActionRepository actions) {
        this.notices = notices;
        this.guard = guard;
        this.actions = actions;
    }

    @Transactional(readOnly = true)
    public List<NoticeSummary> list() {
        return notices.findTop100ByOrderByPinnedDescIdDesc().stream()
                .map(n -> new NoticeSummary(n.getId(), n.getKind(), n.getTitle(), n.isPinned(), n.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public NoticeView get(Long id) {
        return view(notices.findById(id).orElseThrow(WeddingAccess::notFound));
    }

    @Transactional
    public NoticeView create(Long adminId, NoticeRequest req) {
        guard.require(adminId);
        Notice n = notices.save(new Notice(req.kind(), req.title().trim(), req.body().trim(), req.pinned()));
        record(adminId, "notice_create", n.getId(), req.kind());
        return view(n);
    }

    @Transactional
    public NoticeView update(Long adminId, Long id, NoticeRequest req) {
        guard.require(adminId);
        Notice n = notices.findById(id).orElseThrow(WeddingAccess::notFound);
        n.edit(req.kind(), req.title().trim(), req.body().trim(), req.pinned(), Instant.now());
        record(adminId, "notice_update", id, req.kind());
        return view(notices.save(n));
    }

    @Transactional
    public void delete(Long adminId, Long id) {
        guard.require(adminId);
        Notice n = notices.findById(id).orElseThrow(WeddingAccess::notFound);
        notices.delete(n);
        record(adminId, "notice_delete", id, n.getKind());
    }

    private void record(Long adminId, String action, Long targetId, String detail) {
        actions.save(new AdminAction(adminId, action, "notice", targetId, detail, Instant.now()));
    }

    private static NoticeView view(Notice n) {
        return new NoticeView(n.getId(), n.getKind(), n.getTitle(), n.getBody(), n.isPinned(), n.getCreatedAt(),
                n.getUpdatedAt());
    }
}
