package com.eorzeawedding.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 재가입을 막는 이메일. 원문 대신 해시만 가진다. */
@Entity
@Table(name = "banned_emails")
public class BannedEmail {

    @Id
    @Column(name = "email_hash", length = 64)
    private String emailHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected BannedEmail() {
    }

    public BannedEmail(String emailHash) {
        this.emailHash = emailHash;
    }

    public String getEmailHash() {
        return emailHash;
    }
}
