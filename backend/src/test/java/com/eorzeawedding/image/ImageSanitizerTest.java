package com.eorzeawedding.image;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ImageSanitizerTest {

    private static boolean has(byte[] d, String s) {
        return new String(d, StandardCharsets.ISO_8859_1).contains(s);
    }

    private static byte[] jpegWithExif() {
        ByteArrayOutputStream j = new ByteArrayOutputStream();
        j.writeBytes(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1, 1, 0, 0, 1, 0, 1, 0, 0});
        // 방향 6, 그리고 위치 정보를 흉내 낸 글자 GPSMARK
        byte[] exif = {'E', 'x', 'i', 'f', 0, 0, 'I', 'I', 0x2A, 0, 8, 0, 0, 0, 1, 0,
            0x12, 0x01, 3, 0, 1, 0, 0, 0, 6, 0, 0, 0, 0, 0, 0, 0, 'G', 'P', 'S', 'M', 'A', 'R', 'K'};
        int l = exif.length + 2;
        j.writeBytes(new byte[] {(byte) 0xFF, (byte) 0xE1, (byte) (l >> 8), (byte) l});
        j.writeBytes(exif);
        j.writeBytes(new byte[] {(byte) 0xFF, (byte) 0xFE, 0, 6, 'h', 'i', '!', '!'});
        j.writeBytes(new byte[] {(byte) 0xFF, (byte) 0xDB, 0, 4, 1, 2, (byte) 0xFF, (byte) 0xDA, 0, 3, 0, 'D', 'A', 'T', 'A', (byte) 0xFF, (byte) 0xD9});
        return j.toByteArray();
    }

    @Test
    void JPEG는_위치정보와_주석을_지우고_방향과_사진데이터는_남긴다() {
        byte[] out = ImageSanitizer.strip("image/jpeg", jpegWithExif());
        assertFalse(has(out, "GPSMARK"));
        assertFalse(has(out, "hi!!"));
        assertTrue(has(out, "JFIF"));
        assertTrue(has(out, "DATA"));
        assertEquals(0xFF, out[0] & 0xFF);
        assertEquals(0xD8, out[1] & 0xFF);
        assertEquals(0xD9, out[out.length - 1] & 0xFF);
        int ix = new String(out, StandardCharsets.ISO_8859_1).indexOf("Exif");
        assertTrue(ix > 0);
        assertEquals(6, out[ix + 25] & 0xFF); // 방향 값이 남아 있다
    }

    @Test
    void 메타데이터가_없는_JPEG는_그대로다() {
        byte[] plain = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xDB, 0, 4, 1, 2, (byte) 0xFF, (byte) 0xDA, 0, 3, 0, 'X', (byte) 0xFF, (byte) 0xD9};
        assertArrayEquals(plain, ImageSanitizer.strip("image/jpeg", plain));
    }

    @Test
    void PNG는_글자_조각을_지운다() {
        ByteArrayOutputStream p = new ByteArrayOutputStream();
        p.writeBytes(new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10});
        p.writeBytes(new byte[] {0, 0, 0, 0, 'I', 'H', 'D', 'R', 0, 0, 0, 0});
        p.writeBytes(new byte[] {0, 0, 0, 7, 't', 'E', 'X', 't', 'G', 'P', 'S', 'M', 'A', 'R', 'K', 0, 0, 0, 0});
        p.writeBytes(new byte[] {0, 0, 0, 0, 'I', 'E', 'N', 'D', 0, 0, 0, 0});
        byte[] out = ImageSanitizer.strip("image/png", p.toByteArray());
        assertFalse(has(out, "GPSMARK"));
        assertFalse(has(out, "tEXt"));
        assertTrue(has(out, "IHDR"));
        assertTrue(has(out, "IEND"));
    }

    @Test
    void 깨진_PNG도_오류없이_그대로_돌려준다() {
        byte[] truncated = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};
        assertArrayEquals(truncated, ImageSanitizer.strip("image/png", truncated));
    }

    @Test
    void WebP는_EXIF_조각을_지우고_크기를_맞춘다() {
        byte[] vp8x = {'V', 'P', '8', 'X', 10, 0, 0, 0, 0x2C, 0, 0, 0, 0, 0, 0, 0, 0, 0};
        byte[] exif = {'E', 'X', 'I', 'F', 7, 0, 0, 0, 'G', 'P', 'S', 'M', 'A', 'R', 'K', 0};
        byte[] vp8 = {'V', 'P', '8', ' ', 4, 0, 0, 0, 1, 2, 3, 4};
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.writeBytes(new byte[] {'W', 'E', 'B', 'P'});
        body.writeBytes(vp8x);
        body.writeBytes(exif);
        body.writeBytes(vp8);
        int n = body.size();
        ByteArrayOutputStream w = new ByteArrayOutputStream();
        w.writeBytes(new byte[] {'R', 'I', 'F', 'F', (byte) n, (byte) (n >> 8), 0, 0});
        w.writeBytes(body.toByteArray());
        byte[] out = ImageSanitizer.strip("image/webp", w.toByteArray());
        assertFalse(has(out, "GPSMARK"));
        assertTrue(has(out, "VP8 "));
        int riff = (out[4] & 0xFF) | ((out[5] & 0xFF) << 8);
        assertEquals(out.length - 8, riff);
        assertEquals(0x20, out[20] & 0xFF); // Exif 표시가 꺼졌다
    }
}
