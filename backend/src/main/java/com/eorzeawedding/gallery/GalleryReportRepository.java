package com.eorzeawedding.gallery;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GalleryReportRepository extends JpaRepository<GalleryReport, Long> {

    List<GalleryReport> findAllByStatusOrderByIdDesc(String status);

    List<GalleryReport> findAllByPostIdAndStatus(Long postId, String status);

    boolean existsByPostIdAndReporterId(Long postId, Long reporterId);

    long countByStatus(String status);

    long countByStatusAndCreatedAtAfter(String status, Instant after);

    @Modifying
    @Query("delete from GalleryReport r where r.postId = :postId")
    void deleteAllByPost(@Param("postId") Long postId);

    @Modifying
    @Query("delete from GalleryReport r where r.reporterId = :userId")
    void deleteAllByReporter(@Param("userId") Long userId);

    @Modifying
    @Query("delete from GalleryReport r where r.postId in (select p.id from GalleryPost p where p.ownerId = :ownerId)")
    void deleteAllOnPostsOf(@Param("ownerId") Long ownerId);
}
