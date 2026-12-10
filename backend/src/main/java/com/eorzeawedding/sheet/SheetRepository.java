package com.eorzeawedding.sheet;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SheetRepository extends JpaRepository<Sheet, Long> {

    /** 목록에 보이는 글. 종료한 글은 뺀다. 너무 많아지면 검색을 SQL 로 옮긴다. */
    List<Sheet> findTop500ByPublishedTrueAndHiddenFalseAndStatusNotOrderByIdDesc(String status);

    /** 지정한 시각 뒤에 올라온, 지금 지원을 받는 글. 저장한 검색 조건 알림에 쓴다. */
    List<Sheet> findAllByPublishedTrueAndHiddenFalseAndStatusAndPublishedAtAfter(String status, java.time.Instant since);

    List<Sheet> findAllByOwnerIdOrderByIdDesc(Long ownerId);

    /** 운영자가 숨긴 글. 이의가 있을 때 다시 확인하고 되돌리는 데 쓴다. */
    List<Sheet> findTop200ByHiddenTrueOrderByIdDesc();

    long countByOwnerId(Long ownerId);

    @Modifying
    @Query("delete from Sheet s where s.ownerId = :ownerId")
    void deleteAllByOwner(@Param("ownerId") Long ownerId);
}
