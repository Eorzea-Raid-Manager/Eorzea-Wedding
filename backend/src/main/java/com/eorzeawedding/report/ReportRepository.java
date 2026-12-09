package com.eorzeawedding.report;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findTop200ByStatusOrderByIdDesc(String status);

    long countByStatus(String status);

    long countByStatusAndCreatedAtAfter(String status, Instant since);

    /** 웨딩의 방명록 글별로 처리 전 신고가 몇 건인지. [글 번호, 건수] */
    @Query("select r.targetId, count(r) from Report r where r.weddingId = :weddingId "
            + "and r.kind = 'guestbook' and r.status = 'open' group by r.targetId")
    List<Object[]> openGuestbookCounts(@Param("weddingId") Long weddingId);

    /** 글을 숨기거나 지우면 그 글에 대한 처리 전 신고는 끝난 것으로 본다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Report r set r.status = 'resolved', r.resolvedAt = :now where r.weddingId = :weddingId "
            + "and r.kind = 'guestbook' and r.targetId = :targetId and r.status = 'open'")
    int resolveGuestbookReports(@Param("weddingId") Long weddingId, @Param("targetId") Long targetId,
                                @Param("now") Instant now);
}
