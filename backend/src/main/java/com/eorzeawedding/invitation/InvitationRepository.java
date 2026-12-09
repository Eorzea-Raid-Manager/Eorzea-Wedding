package com.eorzeawedding.invitation;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    Optional<Invitation> findByWeddingId(Long weddingId);

    Optional<Invitation> findBySlug(String slug);

    boolean existsBySlug(String slug);

    long countByVisibilityNot(String visibility);

    long countByBlockedAtIsNotNull();

    /** 운영자 검색(주소·제목). q 는 소문자로 바꾸고 와일드카드를 '!'로 막은 값이다. 비어 있으면 전부. */
    @Query("select i from Invitation i where :q = '' or lower(i.slug) like concat('%', :q, '%') escape '!' "
            + "or lower(i.title) like concat('%', :q, '%') escape '!' order by i.id desc")
    Page<Invitation> search(@Param("q") String q, Pageable pageable);
}
