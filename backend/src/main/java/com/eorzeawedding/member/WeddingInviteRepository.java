package com.eorzeawedding.member;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WeddingInviteRepository extends JpaRepository<WeddingInvite, Long> {

    @Query("select i from WeddingInvite i where i.tokenHash = :hash and i.usedAt is null and i.expiresAt > :now")
    Optional<WeddingInvite> findUsable(@Param("hash") String hash, @Param("now") Instant now);

    @Query("select i from WeddingInvite i where i.weddingId = :weddingId and i.usedAt is null "
            + "and i.expiresAt > :now order by i.id desc")
    List<WeddingInvite> findPending(@Param("weddingId") Long weddingId, @Param("now") Instant now);

    @Query("select count(i) from WeddingInvite i where i.weddingId = :weddingId and i.usedAt is null "
            + "and i.expiresAt > :now")
    long countPending(@Param("weddingId") Long weddingId, @Param("now") Instant now);

    /** 두 사람이 동시에 같은 링크를 열어도 한 명만 성공하도록 조건을 걸어 한 번에 갱신한다. */
    @Modifying
    @Query("update WeddingInvite i set i.usedAt = :now, i.usedBy = :userId "
            + "where i.id = :id and i.usedAt is null and i.expiresAt > :now")
    int consume(@Param("id") Long id, @Param("userId") Long userId, @Param("now") Instant now);

    /** 회원 탈퇴 때 초대 기록에 남은 사용자 표시를 비운다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update WeddingInvite i set i.createdBy = null where i.createdBy = :userId")
    int clearCreator(@Param("userId") Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update WeddingInvite i set i.usedBy = null where i.usedBy = :userId")
    int clearUsedBy(@Param("userId") Long userId);
}
