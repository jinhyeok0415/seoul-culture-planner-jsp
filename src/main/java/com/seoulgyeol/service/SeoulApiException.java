package com.seoulgyeol.service;

/** 서울 API 호출/응답 처리 실패. 메시지는 사용자에게 보여줘도 되는 문구로 만든다. */
public class SeoulApiException extends Exception {
    public SeoulApiException(String message) {
        super(message);
    }

    public SeoulApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
