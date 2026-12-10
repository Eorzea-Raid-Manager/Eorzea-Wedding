package com.eorzeawedding.image;

import java.io.ByteArrayOutputStream;
import java.util.Set;

/**
 * 올린 사진에서 촬영 위치(GPS)·기기 정보·시각 같은 메타데이터를 지운다.
 * 사진 자체는 다시 인코딩하지 않으므로 화질은 그대로다. 형식이 이상해도 오류를 내지 않고,
 * 읽을 수 있는 데까지만 걸러 낸 뒤 나머지는 그대로 둔다.
 */
public final class ImageSanitizer {

    private ImageSanitizer() {
    }

    public static byte[] strip(String type, byte[] data) {
        return switch (type) {
            case "image/jpeg" -> stripJpeg(data);
            case "image/png" -> stripPng(data);
            case "image/webp" -> stripWebp(data);
            default -> data;
        };
    }

    // ---- JPEG: APP1(Exif, XMP), APP13(Photoshop/IPTC), COM 구간을 뺀다. 방향 값만 남긴다. ----

    private static byte[] stripJpeg(byte[] d) {
        ByteArrayOutputStream kept = new ByteArrayOutputStream(d.length);
        int orientation = 1;
        int i = 2;
        while (i + 3 < d.length) {
            if ((d[i] & 0xFF) != 0xFF) {
                break;
            }
            int marker = d[i + 1] & 0xFF;
            if (marker == 0xFF) { // 채움 바이트
                i++;
                continue;
            }
            if (marker == 0xDA || marker == 0xD9) { // 이미지 데이터 시작
                break;
            }
            if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD7)) { // 길이 없는 표식
                kept.write(d, i, 2);
                i += 2;
                continue;
            }
            int len = ((d[i + 2] & 0xFF) << 8) | (d[i + 3] & 0xFF);
            if (len < 2 || i + 2 + len > d.length) {
                break;
            }
            if (marker == 0xE1) {
                int o = readExifOrientation(d, i + 4, len - 2);
                if (o > 1) {
                    orientation = o;
                }
            }
            boolean drop = marker == 0xE1 || marker == 0xED || marker == 0xFE;
            if (!drop) {
                kept.write(d, i, 2 + len);
            }
            i += 2 + len;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(d.length);
        out.write(0xFF);
        out.write(0xD8);
        if (orientation > 1) {
            writeOrientationOnly(out, orientation);
        }
        out.write(kept.toByteArray(), 0, kept.size());
        out.write(d, i, d.length - i);
        return out.toByteArray();
    }

    /** Exif 구간에서 Orientation(0x0112) 값을 읽는다. 없거나 이상하면 1. */
    private static int readExifOrientation(byte[] d, int start, int length) {
        if (length < 14 || d[start] != 'E' || d[start + 1] != 'x' || d[start + 2] != 'i' || d[start + 3] != 'f') {
            return 1;
        }
        int t = start + 6;
        int end = start + length;
        boolean little;
        if (d[t] == 'I' && d[t + 1] == 'I') {
            little = true;
        } else if (d[t] == 'M' && d[t + 1] == 'M') {
            little = false;
        } else {
            return 1;
        }
        long ifd = u32(d, t + 4, little);
        int p = (int) (t + ifd);
        if (ifd < 8 || p + 2 > end) {
            return 1;
        }
        int count = u16(d, p, little);
        for (int n = 0; n < count; n++) {
            int e = p + 2 + n * 12;
            if (e + 12 > end) {
                return 1;
            }
            if (u16(d, e, little) == 0x0112) {
                int v = u16(d, e + 8, little);
                return v >= 1 && v <= 8 ? v : 1;
            }
        }
        return 1;
    }

    /** 방향 값 하나만 담은 Exif 구간. 폰 사진이 옆으로 누워 보이지 않게 하려고 남긴다. */
    private static void writeOrientationOnly(ByteArrayOutputStream out, int orientation) {
        byte[] app1 = {
            (byte) 0xFF, (byte) 0xE1, 0x00, 0x22,
            'E', 'x', 'i', 'f', 0, 0,
            'M', 'M', 0x00, 0x2A, 0x00, 0x00, 0x00, 0x08,
            0x00, 0x01,
            0x01, 0x12, 0x00, 0x03, 0x00, 0x00, 0x00, 0x01, 0x00, (byte) orientation, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00
        };
        out.write(app1, 0, app1.length);
    }

    private static int u16(byte[] d, int p, boolean little) {
        int a = d[p] & 0xFF;
        int b = d[p + 1] & 0xFF;
        return little ? (b << 8) | a : (a << 8) | b;
    }

    private static long u32(byte[] d, int p, boolean little) {
        long r = 0;
        for (int k = 0; k < 4; k++) {
            int v = d[p + (little ? 3 - k : k)] & 0xFF;
            r = (r << 8) | v;
        }
        return r;
    }

    // ---- PNG: 글자·시각·Exif 조각을 뺀다. ----

    private static final Set<String> PNG_DROP = Set.of("eXIf", "tEXt", "zTXt", "iTXt", "tIME");

    private static byte[] stripPng(byte[] d) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(d.length);
        out.write(d, 0, 8);
        int i = 8;
        while (i + 12 <= d.length) {
            long len = u32(d, i, false);
            long total = len + 12;
            if (len > Integer.MAX_VALUE - 12 || i + total > d.length) {
                break;
            }
            String name = new String(d, i + 4, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
            if (!PNG_DROP.contains(name)) {
                out.write(d, i, (int) total);
            }
            i += (int) total;
        }
        out.write(d, i, d.length - i);
        return out.toByteArray();
    }

    // ---- WebP: EXIF, XMP 조각을 빼고 헤더 표시를 맞춘다. ----

    private static byte[] stripWebp(byte[] d) {
        ByteArrayOutputStream body = new ByteArrayOutputStream(d.length);
        int i = 12;
        while (i + 8 <= d.length) {
            long size = u32(d, i + 4, true);
            long padded = size + (size & 1);
            long total = 8 + padded;
            if (i + 8 + size > d.length) {
                break;
            }
            String name = new String(d, i, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
            int take = (int) Math.min(total, d.length - i);
            if (!name.equals("EXIF") && !name.equals("XMP ")) {
                byte[] chunk = new byte[take];
                System.arraycopy(d, i, chunk, 0, take);
                if (name.equals("VP8X") && chunk.length > 8) {
                    chunk[8] = (byte) (chunk[8] & ~(0x08 | 0x04)); // Exif, XMP 표시 끄기
                }
                body.write(chunk, 0, chunk.length);
            }
            i += take;
        }
        body.write(d, Math.min(i, d.length), Math.max(0, d.length - i));
        byte[] rest = body.toByteArray();
        byte[] out = new byte[12 + rest.length];
        System.arraycopy(d, 0, out, 0, 12);
        System.arraycopy(rest, 0, out, 12, rest.length);
        long riff = out.length - 8L;
        out[4] = (byte) riff;
        out[5] = (byte) (riff >> 8);
        out[6] = (byte) (riff >> 16);
        out[7] = (byte) (riff >> 24);
        return out;
    }
}
