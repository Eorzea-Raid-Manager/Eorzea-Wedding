package com.eorzeawedding.gallery;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GalleryPostRepository extends JpaRepository<GalleryPost, Long> {

    Page<GalleryPost> findAllByHiddenFalseOrderByIdDesc(Pageable pageable);

    /** 운영자가 숨긴 사진. 이의가 있을 때 다시 확인하고 되돌리는 데 쓴다. */
    List<GalleryPost> findTop200ByHiddenTrueOrderByIdDesc();

    long countByOwnerId(Long ownerId);

    List<GalleryPost> findAllByOwnerId(Long ownerId);

    @Modifying
    @Query("delete from GalleryPost p where p.ownerId = :ownerId")
    void deleteAllByOwner(@Param("ownerId") Long ownerId);
}
