package com.eorzeawedding.sheet;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SheetReportRepository extends JpaRepository<SheetReport, Long> {

    List<SheetReport> findAllByStatusOrderByIdDesc(String status);

    List<SheetReport> findAllBySheetIdAndStatus(Long sheetId, String status);

    boolean existsBySheetIdAndReporterId(Long sheetId, Long reporterId);

    long countByStatus(String status);

    long countByStatusAndCreatedAtAfter(String status, Instant after);

    @Modifying
    @Query("delete from SheetReport r where r.sheetId = :sheetId")
    void deleteAllBySheet(@Param("sheetId") Long sheetId);

    @Modifying
    @Query("delete from SheetReport r where r.reporterId = :userId")
    void deleteAllByReporter(@Param("userId") Long userId);

    @Modifying
    @Query("delete from SheetReport r where r.sheetId in (select s.id from Sheet s where s.ownerId = :ownerId)")
    void deleteAllOnSheetsOf(@Param("ownerId") Long ownerId);
}
