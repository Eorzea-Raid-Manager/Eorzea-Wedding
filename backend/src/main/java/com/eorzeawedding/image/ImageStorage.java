package com.eorzeawedding.image;

/**
 * 사진 파일 저장소. 지금은 로컬 디스크만 있고, 배포할 때 Cloud Storage 구현으로 바꾼다.
 * (Cloud Run 의 디스크는 임시라서 운영에서는 로컬 구현을 쓰면 안 된다.)
 */
public interface ImageStorage {

    void put(String key, byte[] data);

    /** 없으면 null. */
    byte[] get(String key);

    void delete(String key);
}
