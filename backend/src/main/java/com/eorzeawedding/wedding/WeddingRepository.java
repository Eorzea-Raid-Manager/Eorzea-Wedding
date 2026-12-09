package com.eorzeawedding.wedding;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WeddingRepository extends JpaRepository<Wedding, Long> {

    long countByOwnerId(Long ownerId);

    List<Wedding> findAllByOwnerId(Long ownerId);

    /** 완료 처리 후 보관 기간(cutoff 이전에 완료)이 지났는데 아직 사진을 지우지 않은 웨딩. */
    @Query("select w.id from Wedding w where w.status = 'completed' and w.completedAt <= :cutoff "
            + "and w.photosPurgedAt is null order by w.id")
    List<Long> findExpiredForPhotoPurge(@Param("cutoff") java.time.Instant cutoff);

    @Query("select w from Wedding w where w.id in "
            + "(select m.weddingId from WeddingMember m where m.userId = :userId) order by w.id desc")
    List<Wedding> findAllByMember(@Param("userId") Long userId);
}
