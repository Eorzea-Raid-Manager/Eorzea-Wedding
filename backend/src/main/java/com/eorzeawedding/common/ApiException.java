package com.eorzeawedding.common;

import org.springframework.http.HttpStatus;

/** 상태 코드와 오류 코드를 함께 돌려주는 예외. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }
}
