package com.eorzeawedding.wedding;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wedding_members")
public class WeddingMember {

    public static final String OWNER = "owner";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wedding_id", nullable = false)
    private Long weddingId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false)
    private String permission;

    protected WeddingMember() {
    }

    public WeddingMember(Long weddingId, Long userId, String role, Permission permission) {
        this.weddingId = weddingId;
        this.userId = userId;
        this.role = role;
        this.permission = permission.value();
    }

    public Long getWeddingId() {
        return weddingId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRole() {
        return role;
    }

    public Permission getPermission() {
        return Permission.of(permission);
    }

    public void changePermission(Permission permission) {
        this.permission = permission.value();
    }

    public boolean isOwner() {
        return OWNER.equals(role);
    }
}
