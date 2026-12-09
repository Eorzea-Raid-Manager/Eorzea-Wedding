package com.eorzeawedding.common;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * 하객이 쓰는 글(방명록, 회신)에서 욕설을 걸러낸다. 목록은 resources/profanity.txt.
 * 띄어쓰기와 기호를 끼워 넣어 피하는 방식은 막지만, 모든 변형을 잡지는 못한다.
 * 놓친 글은 신고와 주인의 삭제·숨기기로 처리한다.
 */
@Component
public class ProfanityFilter {

    private final boolean enabled;
    /** 띄어쓰기·기호를 없앤 글에서 부분 문자열로 찾는 표현. */
    private final List<String> substrings = new ArrayList<>();
    /** 영문 단어. 단어 단위로만 찾는다. */
    private final Set<String> englishWords = new HashSet<>();

    public ProfanityFilter(@Value("${app.profanity.enabled:true}") boolean enabled) {
        this.enabled = enabled;
        load();
    }

    /** 걸리는 표현이 있으면 400 을 던진다. */
    public void require(String... texts) {
        if (contains(texts)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "profanity",
                    "부적절한 표현이 들어 있어 남길 수 없습니다. 표현을 바꿔 주세요.");
        }
    }

    public boolean contains(String... texts) {
        if (!enabled) {
            return false;
        }
        for (String text : texts) {
            if (text == null || text.isBlank()) {
                continue;
            }
            String squeezed = squeeze(text);
            for (String word : substrings) {
                if (squeezed.contains(word)) {
                    return true;
                }
            }
            for (String token : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
                if (englishWords.contains(token)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 글자와 숫자만 남기고 소문자로 바꾼다. */
    static String squeeze(String text) {
        StringBuilder sb = new StringBuilder();
        text.codePoints().filter(Character::isLetterOrDigit)
                .forEach(cp -> sb.appendCodePoint(Character.toLowerCase(cp)));
        return sb.toString();
    }

    private void load() {
        try (InputStream in = new ClassPathResource("profanity.txt").getInputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.trim();
                if (word.isEmpty() || word.startsWith("#")) {
                    continue;
                }
                if (word.matches("[A-Za-z]+")) {
                    englishWords.add(word.toLowerCase(Locale.ROOT));
                } else {
                    substrings.add(squeeze(word));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("profanity.txt 를 읽지 못했습니다.", e);
        }
    }
}
