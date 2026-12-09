package com.eorzeawedding.user;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    /** 이메일은 소문자로 정규화해서 저장하므로 소문자로 조회한다. */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByCreatedAtAfter(Instant since);

    long countBySuspendedAtIsNotNull();

    /** 운영자 검색. q 는 소문자로 바꾸고 와일드카드를 '!'로 막은 값이다. 비어 있으면 전부. */
    @Query("select u from User u where :q = '' or lower(u.email) like concat('%', :q, '%') escape '!' "
            + "or lower(u.nickname) like concat('%', :q, '%') escape '!' order by u.id desc")
    Page<User> search(@Param("q") String q, Pageable pageable);
}
