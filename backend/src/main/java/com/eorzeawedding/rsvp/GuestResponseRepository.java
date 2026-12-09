package com.eorzeawedding.rsvp;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuestResponseRepository extends JpaRepository<GuestResponse, Long> {

    List<GuestResponse> findAllByInvitationIdOrderByIdDesc(Long invitationId);

    Optional<GuestResponse> findByIdAndInvitationId(Long id, Long invitationId);

    long countByInvitationId(Long invitationId);

    void deleteByInvitationId(Long invitationId);
}
