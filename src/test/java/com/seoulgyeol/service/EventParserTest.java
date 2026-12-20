package com.seoulgyeol.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.seoulgyeol.model.Event;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("서울 API JSON 파싱 → DTO → Event 변환")
class EventParserTest {

    private static String json;
    private static EventParser.Page page;

    @BeforeAll
    static void load() throws IOException, SeoulApiException {
        try (InputStream in = EventParserTest.class.getResourceAsStream("/seoul_sample.json")) {
            assertNotNull(in, "테스트 JSON 샘플이 없습니다.");
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        page = EventParser.parse(json);
    }

    @Test
    @DisplayName("전체 건수·행 수를 읽고, 고유번호 없는 행은 버린다")
    void counts() {
        assertEquals(19896, page.totalCount);
        assertEquals(4, page.rowCount);
        assertEquals(3, page.events.size());
    }

    @Test
    @DisplayName("필드가 DTO 를 거쳐 Event 로 올바르게 변환된다 (한글 포함)")
    void fieldMapping() {
        Event e = page.events.get(0);
        assertEquals("160565", e.getExternalId());
        assertEquals("클래식", e.getCategory());
        assertEquals("동작구", e.getDistrict());
        assertEquals("[윌로우 하우스] 앙상블 페이즈 연말공연", e.getTitle());
        assertEquals(LocalDate.of(2026, 12, 20), e.getStartDate());
        assertEquals(LocalDate.of(2026, 12, 20), e.getEndDate());
        assertEquals("유한양행 윌로우 하우스 파빌리온", e.getPlace());
        assertTrue(e.isFree());
        assertEquals("16:00~18:00", e.getRunTime());
        assertEquals(37.5127577073439, e.getLat(), 1e-12);
        assertEquals(126.934026655089, e.getLng(), 1e-12);
        assertEquals("https://www.instagram.com/p/Dgv-xm4Tsn1/", e.getLinkUrl());
        assertTrue(e.getImageUrl().startsWith("https://culture.seoul.go.kr/"));
    }

    @Test
    @DisplayName("특수문자·퍼센트·이모지 제목이 그대로 보존된다")
    void specialCharacters() {
        Event e = page.events.get(1);
        assertEquals("서울 한글 전시 100% 완전정복_테스트", e.getTitle());
        assertEquals("한글 설명 😀", e.getDescription());
        assertFalse(e.isFree());
        assertEquals("160001", e.getExternalId());
    }

    @Test
    @DisplayName("빈 좌표·이미지·링크는 null, 잘못된 좌표 문자열도 null")
    void emptyOptionals() {
        Event second = page.events.get(1);
        assertNull(second.getLat());
        assertNull(second.getLng());
        assertNull(second.getImageUrl());
        Event third = page.events.get(2);
        assertNull(third.getLat());
        assertNull(third.getLng());
    }

    @Test
    @DisplayName("종료일이 시작일보다 빠르면 시작일로 맞춘다")
    void endBeforeStart() {
        Event e = page.events.get(2);
        assertEquals(LocalDate.of(2026, 12, 10), e.getStartDate());
        assertEquals(LocalDate.of(2026, 12, 10), e.getEndDate());
    }

    @Test
    @DisplayName("INFO-200(데이터 없음)은 빈 결과")
    void noData() throws SeoulApiException {
        EventParser.Page p = EventParser.parse("{\"RESULT\":{\"CODE\":\"INFO-200\",\"MESSAGE\":\"해당하는 데이터가 없습니다.\"}}");
        assertEquals(0, p.totalCount);
        assertTrue(p.events.isEmpty());
    }

    @Test
    @DisplayName("인증키 오류 등 API 오류는 SeoulApiException")
    void apiError() {
        SeoulApiException ex = assertThrows(SeoulApiException.class,
                () -> EventParser.parse("{\"RESULT\":{\"CODE\":\"INFO-100\",\"MESSAGE\":\"인증키가 유효하지 않습니다.\"}}"));
        assertTrue(ex.getMessage().contains("인증키가 유효하지 않습니다."));
    }

    @Test
    @DisplayName("깨진 JSON·빈 응답은 SeoulApiException")
    void brokenJson() {
        assertThrows(SeoulApiException.class, () -> EventParser.parse("{not json"));
        assertThrows(SeoulApiException.class, () -> EventParser.parse(""));
    }

    @Test
    @DisplayName("row 배열이 없는 정상 응답도 빈 목록으로 처리")
    void missingRows() throws SeoulApiException {
        EventParser.Page p = EventParser.parse(
                "{\"culturalEventInfo\":{\"list_total_count\":0,\"RESULT\":{\"CODE\":\"INFO-000\",\"MESSAGE\":\"ok\"}}}");
        assertTrue(p.events.isEmpty());
    }
}
