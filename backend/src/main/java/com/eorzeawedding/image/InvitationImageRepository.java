package com.eorzeawedding.image;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvitationImageRepository extends JpaRepository<InvitationImage, Long> {

    Optional<InvitationImage> findByObjectKey(String objectKey);

    Optional<InvitationImage> findByObjectKeyAndWeddingId(String objectKey, Long weddingId);

    List<InvitationImage> findAllByWeddingId(Long weddingId);

    long countByWeddingId(Long weddingId);

    long countByWeddingIdAndObjectKeyIn(Long weddingId, Collection<String> objectKeys);

    /** 회원 탈퇴 때 올린 사람 표시를 비운다. 사진은 웨딩의 것이므로 지우지 않는다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update InvitationImage i set i.uploaderId = null where i.uploaderId = :userId")
    int clearUploader(@Param("userId") Long userId);
}
