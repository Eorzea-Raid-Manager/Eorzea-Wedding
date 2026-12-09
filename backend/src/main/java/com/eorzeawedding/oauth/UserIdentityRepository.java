package com.eorzeawedding.oauth;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserIdentityRepository extends JpaRepository<UserIdentity, Long> {

    Optional<UserIdentity> findByProviderAndSubject(String provider, String subject);

    /** 주어진 회원 중 해당 외부 로그인이 연결된 회원 번호. */
    @Query("select i.userId from UserIdentity i where i.provider = :provider and i.userId in :userIds")
    List<Long> userIdsWithProvider(@Param("provider") String provider, @Param("userIds") Collection<Long> userIds);

    /** 회원 탈퇴 때 지운다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from UserIdentity i where i.userId = :userId")
    int deleteAllForUser(@Param("userId") Long userId);
}
