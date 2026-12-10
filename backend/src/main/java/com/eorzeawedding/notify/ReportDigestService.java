package com.eorzeawedding.notify;

import com.eorzeawedding.admin.AdminGuard;
import com.eorzeawedding.gallery.GalleryReport;
import com.eorzeawedding.gallery.GalleryReportRepository;
import com.eorzeawedding.inquiry.Inquiry;
import com.eorzeawedding.inquiry.InquiryRepository;
import com.eorzeawedding.mail.MailSender;
import com.eorzeawedding.report.Report;
import com.eorzeawedding.report.ReportRepository;
import com.eorzeawedding.sheet.SheetReport;
import com.eorzeawedding.sheet.SheetReportRepository;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 처리 대기 중인 신고(청첩장·방명록, 언약시트, 갤러리)가 있으면 운영자에게 요약 메일을 보낸다.
 * 신고 내용은 담지 않고 건수와 운영자 화면 주소만 담는다.
 */
@Service
public class ReportDigestService {

    /** 서비스 이름. 메일 제목에 쓴다. 이름을 바꿀 때는 환경 변수 BRAND_NAME 만 바꾼다. */
    @Value("${app.brand-name:EORZEA WEDDING}")
    private String brand = "EORZEA WEDDING";

    private static final Logger log = LoggerFactory.getLogger(ReportDigestService.class);

    public record Result(long open, long recent, int sent, long inquiries) {
    }

    private final ReportRepository reports;
    private final SheetReportRepository sheetReports;
    private final GalleryReportRepository galleryReports;
    private final InquiryRepository inquiryRepo;
    private final AdminGuard admins;
    private final MailSender mail;
    private final String siteUrl;

    public ReportDigestService(ReportRepository reports, SheetReportRepository sheetReports,
                               GalleryReportRepository galleryReports, InquiryRepository inquiryRepo, AdminGuard admins, MailSender mail,
                               @Value("${app.site-url}") String siteUrl) {
        this.reports = reports;
        this.sheetReports = sheetReports;
        this.galleryReports = galleryReports;
        this.inquiryRepo = inquiryRepo;
        this.admins = admins;
        this.mail = mail;
        this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
    }

    @Transactional(readOnly = true)
    public Result send(Instant now) {
        long invitation = reports.countByStatus(Report.OPEN);
        long sheet = sheetReports.countByStatus(SheetReport.OPEN);
        long gallery = galleryReports.countByStatus(GalleryReport.OPEN);
        long open = invitation + sheet + gallery;
        long inquiryOpen = inquiryRepo.countByStatus(Inquiry.OPEN);
        if (open == 0 && inquiryOpen == 0) {
            return new Result(0, 0, 0, 0);
        }
        Instant since = now.minus(Duration.ofHours(24));
        long recent = reports.countByStatusAndCreatedAtAfter(Report.OPEN, since)
                + sheetReports.countByStatusAndCreatedAtAfter(SheetReport.OPEN, since)
                + galleryReports.countByStatusAndCreatedAtAfter(GalleryReport.OPEN, since);
        StringBuilder text = new StringBuilder();
        if (open > 0) {
            text.append("처리를 기다리는 신고가 ").append(open).append("건 있습니다. (최근 24시간에 들어온 신고 ")
                    .append(recent).append("건)\n")
                    .append("청첩장·방명록 ").append(invitation).append("건, 언약시트 ").append(sheet)
                    .append("건, 갤러리 ").append(gallery).append("건\n");
        }
        if (inquiryOpen > 0) {
            text.append("답변을 기다리는 문의가 ").append(inquiryOpen).append("건 있습니다.\n");
        }
        text.append("\n").append(siteUrl).append("/admin\n\n")
                .append("신고와 문의 내용은 메일에 담지 않았습니다. 운영자 화면에서 확인해 주세요.");
        String body = text.toString();
        String subject = "[" + brand + "] "
                + (open > 0 ? "처리 대기 신고 " + open + "건" + (inquiryOpen > 0 ? ", 문의 " + inquiryOpen + "건" : "")
                        : "답변 대기 문의 " + inquiryOpen + "건");
        int sent = 0;
        for (String to : admins.emails()) {
            try {
                mail.send(to, subject, body);
                sent++;
            } catch (RuntimeException e) {
                log.warn("신고 알림 메일을 보내지 못했습니다.", e);
            }
        }
        log.info("신고 알림: 대기={} 최근={} 문의={} 발송={}", open, recent, inquiryOpen, sent);
        return new Result(open, recent, sent, inquiryOpen);
    }
}
