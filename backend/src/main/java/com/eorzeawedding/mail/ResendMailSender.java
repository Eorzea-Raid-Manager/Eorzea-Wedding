package com.eorzeawedding.mail;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Resend HTTPS API(443)로 보낸다. GCP 는 SMTP 25번 포트를 막아 두기 때문에 API 방식을 쓴다.
 * 발송 실패는 예외로 알리고, 호출하는 쪽이 가입·재설정 흐름을 막지 않도록 처리한다.
 */
@Component
@ConditionalOnProperty(name = "app.mail.type", havingValue = "resend")
public class ResendMailSender implements MailSender {

    private static final Logger log = LoggerFactory.getLogger(ResendMailSender.class);
    private static final URI ENDPOINT = URI.create("https://api.resend.com/emails");

    private final String apiKey;
    private final String from;
    private final ObjectMapper mapper;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public ResendMailSender(@Value("${app.mail.resend.api-key:}") String apiKey,
                            @Value("${app.mail.from}") String from, ObjectMapper mapper) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("app.mail.type 이 resend 인데 RESEND_API_KEY 가 비어 있습니다.");
        }
        this.apiKey = apiKey;
        this.from = from;
        this.mapper = mapper;
    }

    @Override
    public void send(String to, String subject, String text) {
        try {
            String body = mapper.writeValueAsString(Map.of("from", from, "to", List.of(to),
                    "subject", subject, "text", text));
            HttpRequest request = HttpRequest.newBuilder(ENDPOINT)
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                // 응답 본문에는 받는 사람 주소가 들어갈 수 있어 상태 코드만 남긴다.
                log.warn("Resend 발송 실패: status={}", response.statusCode());
                throw new IllegalStateException("메일 발송에 실패했습니다. status=" + response.statusCode());
            }
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        } catch (IOException e) {
            throw new IllegalStateException("메일 발송 중 연결에 실패했습니다.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("메일 발송이 중단되었습니다.", e);
        }
    }
}
