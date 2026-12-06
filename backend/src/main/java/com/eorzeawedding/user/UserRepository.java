package com.eorzeawedding.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    /** 이메일은 소문자로 정규화해서 저장하므로 소문자로 조회한다. */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
