package com.eorzeawedding.user;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BannedEmailRepository extends JpaRepository<BannedEmail, String> {
}
