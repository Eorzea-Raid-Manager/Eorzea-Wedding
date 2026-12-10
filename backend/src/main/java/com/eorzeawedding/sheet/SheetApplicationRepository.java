package com.eorzeawedding.sheet;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SheetApplicationRepository extends JpaRepository<SheetApplication, Long> {

    List<SheetApplication> findAllBySheetIdOrderByIdDesc(Long sheetId);

    List<SheetApplication> findAllByApplicantIdOrderByIdDesc(Long applicantId);

    Optional<SheetApplication> findBySheetIdAndApplicantId(Long sheetId, Long applicantId);

    Optional<SheetApplication> findByIdAndSheetId(Long id, Long sheetId);

    long countBySheetId(Long sheetId);

    List<SheetApplication> findAllByCreatedAtAfter(java.time.Instant since);

    List<SheetApplication> findAllByStatusAndDecidedAtAfter(String status, java.time.Instant since);

    @Modifying
    @Query("delete from SheetApplication a where a.sheetId = :sheetId")
    void deleteAllBySheet(@Param("sheetId") Long sheetId);

    @Modifying
    @Query("delete from SheetApplication a where a.applicantId = :userId")
    void deleteAllByApplicant(@Param("userId") Long userId);

    @Modifying
    @Query("delete from SheetApplication a where a.sheetId in (select s.id from Sheet s where s.ownerId = :ownerId)")
    void deleteAllOnSheetsOf(@Param("ownerId") Long ownerId);
}
