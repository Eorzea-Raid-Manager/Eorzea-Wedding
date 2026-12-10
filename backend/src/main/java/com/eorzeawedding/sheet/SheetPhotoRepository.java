package com.eorzeawedding.sheet;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SheetPhotoRepository extends JpaRepository<SheetPhoto, Long> {

    List<SheetPhoto> findAllBySheetIdOrderByIdAsc(Long sheetId);

    Optional<SheetPhoto> findByIdAndSheetId(Long id, Long sheetId);

    long countBySheetId(Long sheetId);

    @Modifying
    @Query("delete from SheetPhoto p where p.sheetId = :sheetId")
    void deleteAllBySheet(@Param("sheetId") Long sheetId);

    @Modifying
    @Query("delete from SheetPhoto p where p.sheetId in (select s.id from Sheet s where s.ownerId = :ownerId)")
    void deleteAllOnSheetsOf(@Param("ownerId") Long ownerId);

    @Query("select p from SheetPhoto p where p.sheetId in (select s.id from Sheet s where s.ownerId = :ownerId)")
    List<SheetPhoto> findAllOnSheetsOf(@Param("ownerId") Long ownerId);
}
