package com.eorzeawedding.wedding;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeddingMemberRepository extends JpaRepository<WeddingMember, Long> {

    Optional<WeddingMember> findByWeddingIdAndUserId(Long weddingId, Long userId);

    List<WeddingMember> findAllByWeddingIdOrderByIdAsc(Long weddingId);

    long countByWeddingId(Long weddingId);
}
