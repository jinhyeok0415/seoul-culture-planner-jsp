package com.seoulgyeol.service;

/** 찾는 행사·찜·후기가 없거나, 다른 사용자의 데이터라 접근할 수 없을 때 (둘을 구분하지 않고 404 로 응답한다). */
public class ResourceNotFoundException extends Exception {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
