package com.eorzeawedding.wedding;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WeddingRepository extends JpaRepository<Wedding, Long> {

    long countByOwnerId(Long ownerId);

    List<Wedding> findAllByOwnerId(Long ownerId);

    @Query("select w from Wedding w where w.id in "
            + "(select m.weddingId from WeddingMember m where m.userId = :userId) order by w.id desc")
    List<Wedding> findAllByMember(@Param("userId") Long userId);
}
