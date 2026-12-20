package com.seoulgyeol.model;

import java.util.List;

/** 페이지네이션 결과 (한 페이지 분량 + 전체 건수). */
public class PageResult<T> {
    private final List<T> items;
    private final long total;
    private final int page;
    private final int pageSize;

    public PageResult(List<T> items, long total, int page, int pageSize) {
        this.items = items;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
    }

    public List<T> getItems() { return items; }
    public long getTotal() { return total; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }

    public int getTotalPages() {
        return (int) Math.max(1, Math.ceil(total / (double) pageSize));
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** 현재 페이지 주변 최대 5개 번호 (React 버전의 pageWindow 와 같은 규칙) */
    public List<Integer> getPageNumbers() {
        int totalPages = getTotalPages();
        int size = 5;
        int start = Math.max(1, Math.min(page - size / 2, totalPages - size + 1));
        int end = Math.min(totalPages, start + size - 1);
        java.util.ArrayList<Integer> list = new java.util.ArrayList<>();
        for (int i = start; i <= end; i++) {
            list.add(i);
        }
        return list;
    }
}
