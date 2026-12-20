package com.seoulgyeol.model;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * 행사 검색 조건. 요청 파라미터를 검증해 허용된 값만 담는다.
 * period / sort 는 화이트리스트로만 받으므로 ORDER BY 에 문자열이 그대로 들어가지 않는다. (SQL 인젝션 방지)
 */
public class EventSearchCriteria {
    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final Set<String> PERIODS = Set.of("current", "ongoing", "upcoming", "ended", "all");

    /** 정렬 키 → ORDER BY 절 (보조 정렬 id 로 페이지 경계가 흔들리지 않게 한다) */
    public static final Map<String, String> SORTS = Map.of(
            "end_asc", "end_date ASC, id ASC",
            "start_asc", "start_date ASC, id ASC",
            "start_desc", "start_date DESC, id ASC",
            "title_asc", "title ASC, id ASC");

    private String q = "";
    private String category = "";
    private String district = "";
    private boolean free;
    private String period = "current";
    private String sort = "end_asc";
    private int page = 1;
    private int pageSize = DEFAULT_PAGE_SIZE;

    /** 요청 파라미터 접근 함수(예: request::getParameter)로부터 만든다. 잘못된 값은 기본값으로 되돌린다. */
    public static EventSearchCriteria from(Function<String, String> param) {
        EventSearchCriteria c = new EventSearchCriteria();
        c.q = clean(param.apply("q"));
        c.category = clean(param.apply("category"));
        c.district = clean(param.apply("district"));
        c.free = "1".equals(param.apply("free")) || "true".equals(param.apply("free"));
        String period = clean(param.apply("period"));
        c.period = PERIODS.contains(period) ? period : "current";
        String sort = clean(param.apply("sort"));
        c.sort = SORTS.containsKey(sort) ? sort : "end_asc";
        try {
            c.page = Math.max(1, Integer.parseInt(clean(param.apply("page"))));
        } catch (NumberFormatException e) {
            c.page = 1;
        }
        return c;
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    public String getOrderBy() {
        return SORTS.get(sort);
    }

    public int getOffset() {
        return (page - 1) * pageSize;
    }

    /** 검색어가 있는지 — 결과 없음 안내 문구를 고를 때 사용 */
    public boolean isFiltered() {
        return !q.isEmpty() || !category.isEmpty() || !district.isEmpty() || free
                || !"current".equals(period) || !"end_asc".equals(sort);
    }

    /** 페이지 링크용 쿼리스트링 (page 제외, 기본값은 생략, 한글은 UTF-8 로 인코딩). 예: q=%EC%A0%84%EC%8B%9C&free=1 */
    public String getBaseQuery() {
        StringBuilder sb = new StringBuilder();
        append(sb, "q", q);
        append(sb, "category", category);
        append(sb, "district", district);
        if (free) {
            append(sb, "free", "1");
        }
        if (!"current".equals(period)) {
            append(sb, "period", period);
        }
        if (!"end_asc".equals(sort)) {
            append(sb, "sort", sort);
        }
        return sb.toString();
    }

    private static void append(StringBuilder sb, String key, String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        if (sb.length() > 0) {
            sb.append('&');
        }
        sb.append(key).append('=').append(java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8));
    }

    public String getQ() { return q; }
    public void setQ(String q) { this.q = clean(q); }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = clean(category); }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = clean(district); }
    public boolean isFree() { return free; }
    public void setFree(boolean free) { this.free = free; }
    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = PERIODS.contains(period) ? period : "current"; }
    public String getSort() { return sort; }
    public void setSort(String sort) { this.sort = SORTS.containsKey(sort) ? sort : "end_asc"; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = Math.max(1, page); }
    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = Math.max(1, Math.min(pageSize, 100)); }
}
