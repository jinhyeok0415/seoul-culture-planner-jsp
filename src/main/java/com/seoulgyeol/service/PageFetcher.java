package com.seoulgyeol.service;

/** 서울 API 한 페이지를 가져오는 동작. 테스트에서는 가짜 구현으로 바꿔 끼운다. */
@FunctionalInterface
public interface PageFetcher {
    /** @return 응답 JSON 문자열 */
    String fetch(int start, int end) throws SeoulApiException;
}
