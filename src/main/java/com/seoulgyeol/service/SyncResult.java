package com.seoulgyeol.service;

/** 수집 결과 요약 (REST 응답 JSON 으로도 그대로 나간다). */
public class SyncResult {
    public final boolean skipped;
    public final int fetched;
    public final int saved;
    public final int total;
    public final String message;

    public SyncResult(boolean skipped, int fetched, int saved, int total, String message) {
        this.skipped = skipped;
        this.fetched = fetched;
        this.saved = saved;
        this.total = total;
        this.message = message;
    }
}
