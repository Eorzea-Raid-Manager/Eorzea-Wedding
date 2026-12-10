package com.eorzeawedding.sheet;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SheetBlockRepository extends JpaRepository<SheetBlock, Long> {

    boolean existsByBlockerIdAndBlockedId(Long blockerId, Long blockedId);

    long countByBlockerId(Long blockerId);

    List<SheetBlock> findAllByBlockerIdOrderByIdDesc(Long blockerId);

    Optional<SheetBlock> findByIdAndBlockerId(Long id, Long blockerId);

    @Query("select b.blockedId from SheetBlock b where b.blockerId = :userId")
    List<Long> blockedBy(@Param("userId") Long userId);

    @Query("select b.blockerId from SheetBlock b where b.blockedId = :userId")
    List<Long> blockersOf(@Param("userId") Long userId);

    @Modifying
    @Query("delete from SheetBlock b where b.blockerId = :userId or b.blockedId = :userId")
    void deleteAllOf(@Param("userId") Long userId);
}
