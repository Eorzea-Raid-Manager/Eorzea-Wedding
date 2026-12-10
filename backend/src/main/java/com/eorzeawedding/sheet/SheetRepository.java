package com.eorzeawedding.sheet;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SheetRepository extends JpaRepository<Sheet, Long> {

    /** 목록에 보이는 글. 종료한 글은 뺀다. 너무 많아지면 검색을 SQL 로 옮긴다. */
    List<Sheet> findTop500ByPublishedTrueAndHiddenFalseAndStatusNotOrderByIdDesc(String status);

    List<Sheet> findAllByOwnerIdOrderByIdDesc(Long ownerId);

    long countByOwnerId(Long ownerId);

    @Modifying
    @Query("delete from Sheet s where s.ownerId = :ownerId")
    void deleteAllByOwner(@Param("ownerId") Long ownerId);
}
