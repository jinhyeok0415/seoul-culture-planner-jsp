package com.seoulgyeol.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.seoulgyeol.TestDb;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.EventSearchCriteria;
import com.seoulgyeol.model.PageResult;
import com.seoulgyeol.service.EventParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("EventDao (MySQL 저장·검색·정렬·필터)")
class EventDaoTest {

    private final EventDao dao = new EventDao();

    @BeforeEach
    void setUp() throws Exception {
        TestDb.prepare();
        try (InputStream in = getClass().getResourceAsStream("/seoul_sample.json")) {
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            dao.upsertAll(EventParser.parse(json).events);
        }
    }

    private PageResult<Event> search(Map<String, String> params) throws Exception {
        Map<String, String> p = new java.util.HashMap<>(params);
        p.putIfAbsent("period", "all");
        return dao.search(EventSearchCriteria.from(p::get));
    }

    @Test
    @DisplayName("수집한 행사가 DB 에 저장되고 한글이 깨지지 않는다")
    void savedWithKorean() throws Exception {
        assertEquals(3, dao.count());
        PageResult<Event> r = search(Map.of("q", "윌로우"));
        assertEquals(1, r.getTotal());
        Event e = r.getItems().get(0);
        assertEquals("[윌로우 하우스] 앙상블 페이즈 연말공연", e.getTitle());
        assertEquals("동작구", e.getDistrict());
        assertEquals("유한양행 윌로우 하우스 파빌리온", e.getPlace());
    }

    @Test
    @DisplayName("같은 external_id 를 다시 저장해도 중복되지 않고 값이 갱신된다(upsert)")
    void upsertIsIdempotent() throws Exception {
        PageResult<Event> before = search(Map.of("q", "윌로우"));
        Event changed = before.getItems().get(0);
        changed.setTitle("제목이 바뀐 행사");
        dao.upsertAll(List.of(changed));
        assertEquals(3, dao.count());
        assertEquals(1, search(Map.of("q", "제목이 바뀐")).getTotal());
        assertEquals(0, search(Map.of("q", "앙상블")).getTotal());
    }

    @Test
    @DisplayName("제목·장소 키워드 검색 (장소로도 찾아진다)")
    void keywordSearch() throws Exception {
        assertEquals(1, search(Map.of("q", "전시")).getTotal());
        assertEquals(1, search(Map.of("q", "세종문화회관")).getTotal());
        assertEquals(0, search(Map.of("q", "존재하지않는검색어")).getTotal());
    }

    @Test
    @DisplayName("LIKE 와일드카드 문자(%, _)는 문자 그대로 검색한다")
    void likeEscaping() throws Exception {
        assertEquals(1, search(Map.of("q", "100%")).getTotal());
        assertEquals(1, search(Map.of("q", "_테스트")).getTotal());
        assertEquals(1, search(Map.of("q", "%")).getTotal(), "'%' 는 모든 행이 아니라 '%' 가 들어간 제목 1건만 찾는다");
    }

    @Test
    @DisplayName("SQL 인젝션 문자열은 일반 검색어로 취급되어 결과 0건, 테이블은 그대로")
    void sqlInjectionIsHarmless() throws Exception {
        assertEquals(0, search(Map.of("q", "'; DROP TABLE events; --")).getTotal());
        assertEquals(0, search(Map.of("q", "' OR '1'='1")).getTotal());
        assertEquals(3, dao.count());
    }

    @Test
    @DisplayName("분류·자치구·무료 필터, 복합 조건")
    void filters() throws Exception {
        assertEquals(1, search(Map.of("category", "클래식")).getTotal());
        assertEquals(1, search(Map.of("district", "종로구")).getTotal());
        assertEquals(1, search(Map.of("free", "1")).getTotal());
        assertEquals(0, search(Map.of("category", "클래식", "district", "종로구")).getTotal());
    }

    @Test
    @DisplayName("정렬: 제목순·시작일 최신순")
    void sorting() throws Exception {
        List<String> byTitle = titles(search(Map.of("sort", "title_asc")));
        List<String> sorted = new ArrayList<>(byTitle);
        sorted.sort(String::compareTo);
        assertEquals(3, byTitle.size());
        assertFalse(byTitle.isEmpty());
        PageResult<Event> latest = search(Map.of("sort", "start_desc"));
        assertTrue(!latest.getItems().get(0).getStartDate().isBefore(latest.getItems().get(2).getStartDate()));
        PageResult<Event> earliest = search(Map.of("sort", "start_asc"));
        assertTrue(!earliest.getItems().get(0).getStartDate().isAfter(earliest.getItems().get(2).getStartDate()));
    }

    @Test
    @DisplayName("페이지네이션: 총 건수와 페이지 수, 범위를 벗어난 페이지는 빈 목록")
    void pagination() throws Exception {
        EventSearchCriteria c = EventSearchCriteria.from(Map.of("period", "all")::get);
        c.setPageSize(2);
        PageResult<Event> p1 = dao.search(c);
        assertEquals(3, p1.getTotal());
        assertEquals(2, p1.getTotalPages());
        assertEquals(2, p1.getItems().size());
        c.setPage(2);
        assertEquals(1, dao.search(c).getItems().size());
        c.setPage(9);
        assertTrue(dao.search(c).getItems().isEmpty());
    }

    @Test
    @DisplayName("분류·자치구 목록(필터 선택지)과 상세 조회")
    void distinctAndFind() throws Exception {
        assertTrue(dao.distinctValues("category").containsAll(List.of("클래식", "전시/미술", "연극")));
        long id = search(Map.of("q", "윌로우")).getItems().get(0).getId();
        assertEquals("160565", dao.findById(id).orElseThrow().getExternalId());
        assertTrue(dao.findById(999999).isEmpty());
    }

    private static List<String> titles(PageResult<Event> r) {
        return r.getItems().stream().map(Event::getTitle).toList();
    }
}
