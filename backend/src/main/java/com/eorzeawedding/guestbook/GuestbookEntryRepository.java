package com.eorzeawedding.guestbook;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuestbookEntryRepository extends JpaRepository<GuestbookEntry, Long> {

    List<GuestbookEntry> findTop50ByWeddingIdAndVisibilityOrderByIdDesc(Long weddingId, String visibility);

    List<GuestbookEntry> findAllByWeddingIdOrderByIdDesc(Long weddingId);

    Optional<GuestbookEntry> findByIdAndWeddingId(Long id, Long weddingId);

    long countByWeddingId(Long weddingId);
}
