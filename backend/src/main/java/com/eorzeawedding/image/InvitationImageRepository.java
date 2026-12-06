package com.eorzeawedding.image;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationImageRepository extends JpaRepository<InvitationImage, Long> {

    Optional<InvitationImage> findByObjectKey(String objectKey);

    Optional<InvitationImage> findByObjectKeyAndWeddingId(String objectKey, Long weddingId);

    List<InvitationImage> findAllByWeddingId(Long weddingId);

    long countByWeddingId(Long weddingId);

    long countByWeddingIdAndObjectKeyIn(Long weddingId, Collection<String> objectKeys);
}
