package com.seoulgyeol.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** 입력값 검증 실패. 필드명 → 안내 문구 목록을 담아 JSP/REST 응답에 그대로 보여준다. */
public class ValidationException extends Exception {
    private final Map<String, String> errors;

    public ValidationException(Map<String, String> errors) {
        super("입력값을 확인해 주세요.");
        this.errors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    public ValidationException(String field, String message) {
        this(Map.of(field, message));
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
