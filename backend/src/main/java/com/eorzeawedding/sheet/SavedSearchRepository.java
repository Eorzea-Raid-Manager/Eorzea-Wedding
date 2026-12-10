package com.eorzeawedding.sheet;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SavedSearchRepository extends JpaRepository<SavedSearch, Long> {

    List<SavedSearch> findAllByUserIdOrderByIdDesc(Long userId);

    long countByUserId(Long userId);

    Optional<SavedSearch> findByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("delete from SavedSearch s where s.userId = :userId")
    void deleteAllOf(@Param("userId") Long userId);
}
