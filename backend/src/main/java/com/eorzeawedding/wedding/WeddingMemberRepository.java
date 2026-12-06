package com.eorzeawedding.wedding;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeddingMemberRepository extends JpaRepository<WeddingMember, Long> {

    Optional<WeddingMember> findByWeddingIdAndUserId(Long weddingId, Long userId);
}
