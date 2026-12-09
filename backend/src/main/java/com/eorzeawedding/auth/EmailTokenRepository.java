package com.eorzeawedding.auth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailTokenRepository extends JpaRepository<EmailToken, Long> {

    Optional<EmailToken> findByTokenHash(String tokenHash);

    /** 새 링크를 보내면 같은 용도의 이전 링크는 쓸 수 없게 지운다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from EmailToken t where t.userId = :userId and t.purpose = :purpose")
    int deleteByUserAndPurpose(@Param("userId") Long userId, @Param("purpose") String purpose);

    /** 회원 탈퇴 때 지운다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from EmailToken t where t.userId = :userId")
    int deleteAllForUser(@Param("userId") Long userId);
}
