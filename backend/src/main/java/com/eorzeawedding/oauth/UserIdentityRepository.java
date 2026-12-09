package com.eorzeawedding.oauth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserIdentityRepository extends JpaRepository<UserIdentity, Long> {

    Optional<UserIdentity> findByProviderAndSubject(String provider, String subject);

    /** 회원 탈퇴 때 지운다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from UserIdentity i where i.userId = :userId")
    int deleteAllForUser(@Param("userId") Long userId);
}
