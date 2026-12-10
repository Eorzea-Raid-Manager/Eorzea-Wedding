package com.eorzeawedding.inquiry;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InquiryRepository extends JpaRepository<Inquiry, Long> {

    Optional<Inquiry> findByAccessToken(String accessToken);

    Optional<Inquiry> findByIdAndUserId(Long id, Long userId);

    List<Inquiry> findAllByUserIdOrderByIdDesc(Long userId);

    List<Inquiry> findTop200ByOrderByIdDesc();

    List<Inquiry> findTop200ByStatusOrderByIdDesc(String status);

    long countByStatus(String status);

    @Query("select i.id from Inquiry i where i.userId = :userId")
    List<Long> idsOfUser(@Param("userId") Long userId);

    @Query("select i.id from Inquiry i where i.status = 'done' and i.resolvedAt < :cutoff")
    List<Long> idsResolvedBefore(@Param("cutoff") Instant cutoff);
}
