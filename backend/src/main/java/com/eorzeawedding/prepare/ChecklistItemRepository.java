package com.eorzeawedding.prepare;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, Long> {

    List<ChecklistItem> findAllByWeddingIdOrderByIdAsc(Long weddingId);

    Optional<ChecklistItem> findByIdAndWeddingId(Long id, Long weddingId);

    long countByWeddingId(Long weddingId);
}
