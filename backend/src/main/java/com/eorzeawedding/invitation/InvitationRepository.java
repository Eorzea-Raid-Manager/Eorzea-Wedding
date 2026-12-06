package com.eorzeawedding.invitation;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    Optional<Invitation> findByWeddingId(Long weddingId);

    Optional<Invitation> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
