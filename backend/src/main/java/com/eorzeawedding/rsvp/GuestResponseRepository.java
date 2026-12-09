package com.eorzeawedding.rsvp;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuestResponseRepository extends JpaRepository<GuestResponse, Long> {

    List<GuestResponse> findAllByInvitationIdOrderByIdDesc(Long invitationId);

    Optional<GuestResponse> findByIdAndInvitationId(Long id, Long invitationId);

    long countByInvitationId(Long invitationId);

    /** 알림 메일용: 이 시각 뒤에 받은 회신. */
    List<GuestResponse> findAllByCreatedAtAfter(java.time.Instant since);

    void deleteByInvitationId(Long invitationId);
}
