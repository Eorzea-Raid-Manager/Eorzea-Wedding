package com.eorzeawedding.image;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** 실제 버킷 없이 Cloud Storage 클라이언트를 흉내 내어 저장소 규칙만 확인한다. */
class GcsImageStorageTest {

    private static final String KEY = "3f2b8c1e-5d4a-4b6f-9a7c-1e2d3f4a5b6c";

    private final Storage client = mock(Storage.class);
    private final GcsImageStorage storage = new GcsImageStorage(client, "my-bucket", "images/");

    @Test
    void 버킷의_접두사_아래에_저장한다() {
        byte[] data = {1, 2, 3};
        storage.put(KEY, data);

        ArgumentCaptor<BlobInfo> info = ArgumentCaptor.forClass(BlobInfo.class);
        verify(client).create(info.capture(), eq(data));
        assertEquals("my-bucket", info.getValue().getBucket());
        assertEquals("images/" + KEY, info.getValue().getName());
    }

    @Test
    void 읽은_내용을_돌려주고_없으면_null() {
        byte[] data = {9, 8, 7};
        when(client.readAllBytes(any(BlobId.class))).thenReturn(data);
        assertArrayEquals(data, storage.get(KEY));

        when(client.readAllBytes(any(BlobId.class))).thenThrow(new StorageException(404, "not found"));
        assertNull(storage.get(KEY));
    }

    @Test
    void 없음_이외의_오류는_그대로_올린다() {
        when(client.readAllBytes(any(BlobId.class))).thenThrow(new StorageException(500, "boom"));
        assertThrows(StorageException.class, () -> storage.get(KEY));
    }

    @Test
    void 지울_때도_같은_이름을_쓴다() {
        storage.delete(KEY);
        verify(client).delete(BlobId.of("my-bucket", "images/" + KEY));
    }

    @Test
    void 이상한_키는_저장소에_닿기_전에_막는다() {
        assertThrows(IllegalArgumentException.class, () -> storage.put("../secret", new byte[] {1}));
        assertThrows(IllegalArgumentException.class, () -> storage.get("a/b"));
        assertThrows(IllegalArgumentException.class, () -> storage.delete(""));
        verify(client, never()).create(any(BlobInfo.class), any(byte[].class));
    }

    @Test
    void 버킷_이름이_없으면_시작하지_못한다() {
        assertThrows(IllegalStateException.class, () -> new GcsImageStorage(client, " ", "images/"));
    }
}
