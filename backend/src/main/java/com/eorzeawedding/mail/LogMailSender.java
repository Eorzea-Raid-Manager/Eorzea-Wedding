package com.eorzeawedding.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 실제로 보내지 않고 로그에 내용을 남긴다. 내 PC 개발과 테스트용이라 인증 링크를 로그에서 복사해 쓴다. */
@Component
@ConditionalOnProperty(name = "app.mail.type", havingValue = "log", matchIfMissing = true)
public class LogMailSender implements MailSender {

    private static final Logger log = LoggerFactory.getLogger(LogMailSender.class);

    @Override
    public void send(String to, String subject, String text) {
        log.info("[메일 미발송] 받는 사람={} 제목={}\n{}", to, subject, text);
    }
}
