package com.eorzeawedding.rsvp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 하객이 청첩장에서 보낸 참석 회신. */
@Entity
@Table(name = "invitation_responses")
public class GuestResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invitation_id", nullable = false)
    private Long invitationId;

    @Column(name = "guest_name", nullable = false)
    private String guestName;

    private String world;

    @Column(name = "attendance_status", nullable = false)
    private String attendanceStatus;

    @Column(name = "companion_count", nullable = false)
    private int companionCount;

    private String message;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected GuestResponse() {
    }

    public GuestResponse(Long invitationId, String guestName, String world, String attendanceStatus,
                         int companionCount, String message) {
        this.invitationId = invitationId;
        this.guestName = guestName;
        this.world = world;
        this.attendanceStatus = attendanceStatus;
        this.companionCount = companionCount;
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public Long getInvitationId() {
        return invitationId;
    }

    public String getGuestName() {
        return guestName;
    }

    public String getWorld() {
        return world;
    }

    public String getAttendanceStatus() {
        return attendanceStatus;
    }

    public int getCompanionCount() {
        return companionCount;
    }

    public String getMessage() {
        return message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
