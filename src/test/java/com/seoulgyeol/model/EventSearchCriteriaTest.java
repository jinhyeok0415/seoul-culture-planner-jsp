package com.seoulgyeol.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("행사 검색 조건 (화이트리스트·기본값)")
class EventSearchCriteriaTest {

    private static EventSearchCriteria of(Map<String, String> m) {
        return EventSearchCriteria.from(m::get);
    }

    @Test
    @DisplayName("파라미터가 없으면 기본값(진행중·예정, 종료 임박순, 1페이지)")
    void defaults() {
        EventSearchCriteria c = of(Map.of());
        assertEquals("", c.getQ());
        assertEquals("current", c.getPeriod());
        assertEquals("end_asc", c.getSort());
        assertEquals(1, c.getPage());
        assertEquals(0, c.getOffset());
        assertFalse(c.isFiltered());
        assertEquals("", c.getBaseQuery());
    }

    @Test
    @DisplayName("허용되지 않은 정렬값(SQL 조각)은 기본 정렬로 되돌린다")
    void sortWhitelist() {
        EventSearchCriteria c = of(Map.of("sort", "title; DROP TABLE events"));
        assertEquals("end_asc", c.getSort());
        assertEquals(EventSearchCriteria.SORTS.get("end_asc"), c.getOrderBy());
    }

    @Test
    @DisplayName("허용된 정렬값은 대응하는 ORDER BY 로 바뀐다")
    void sortMapping() {
        for (String key : EventSearchCriteria.SORTS.keySet()) {
            EventSearchCriteria c = of(Map.of("sort", key));
            assertEquals(key, c.getSort());
            assertEquals(EventSearchCriteria.SORTS.get(key), c.getOrderBy());
        }
    }

    @Test
    @DisplayName("잘못된 기간·페이지 값은 기본값")
    void invalidPeriodAndPage() {
        assertEquals("current", of(Map.of("period", "forever")).getPeriod());
        assertEquals(1, of(Map.of("page", "abc")).getPage());
        assertEquals(1, of(Map.of("page", "-5")).getPage());
        assertEquals(1, of(Map.of("page", "0")).getPage());
    }

    @Test
    @DisplayName("페이지 번호에 따라 OFFSET 이 계산된다")
    void offset() {
        EventSearchCriteria c = of(Map.of("page", "3"));
        assertEquals(3, c.getPage());
        assertEquals(24, c.getOffset());
    }

    @Test
    @DisplayName("검색어 공백 제거, 한글 검색어가 URL 인코딩된 쿼리스트링이 된다")
    void koreanBaseQuery() {
        EventSearchCriteria c = of(Map.of("q", "  전시 ", "free", "1", "sort", "title_asc"));
        assertEquals("전시", c.getQ());
        assertTrue(c.isFree());
        assertTrue(c.isFiltered());
        assertEquals("q=%EC%A0%84%EC%8B%9C&free=1&sort=title_asc", c.getBaseQuery());
    }

    @Test
    @DisplayName("페이지 크기는 1~100 으로 제한된다")
    void pageSizeBounds() {
        EventSearchCriteria c = new EventSearchCriteria();
        c.setPageSize(0);
        assertEquals(1, c.getPageSize());
        c.setPageSize(100000);
        assertEquals(100, c.getPageSize());
    }
}
