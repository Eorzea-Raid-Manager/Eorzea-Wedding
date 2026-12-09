package com.eorzeawedding.wedding;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WeddingMemberRepository extends JpaRepository<WeddingMember, Long> {

    Optional<WeddingMember> findByWeddingIdAndUserId(Long weddingId, Long userId);

    List<WeddingMember> findAllByWeddingIdOrderByIdAsc(Long weddingId);

    long countByWeddingId(Long weddingId);

    /** 회원 탈퇴 때 이 사용자의 멤버 기록(다른 사람의 웨딩에 참여한 것)을 지운다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from WeddingMember m where m.userId = :userId")
    int deleteAllForUser(@Param("userId") Long userId);
}
