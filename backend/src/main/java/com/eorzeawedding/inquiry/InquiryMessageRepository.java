package com.eorzeawedding.inquiry;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InquiryMessageRepository extends JpaRepository<InquiryMessage, Long> {

    List<InquiryMessage> findAllByInquiryIdOrderByIdAsc(Long inquiryId);

    List<InquiryMessage> findAllByInquiryIdInOrderByIdAsc(Collection<Long> inquiryIds);

    long countByInquiryIdAndSender(Long inquiryId, String sender);

    @Modifying
    @Query("delete from InquiryMessage m where m.inquiryId in :ids")
    void deleteAllOf(@Param("ids") Collection<Long> ids);
}
