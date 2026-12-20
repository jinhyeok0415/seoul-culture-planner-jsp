package com.seoulgyeol.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.seoulgyeol.TestDb;
import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.model.EventSearchCriteria;
import com.seoulgyeol.model.Review;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ReviewService (후기 CRUD, 검증, 소유자 격리, MySQL)")
class ReviewServiceTest {

    private final ReviewService reviews = new ReviewService();
    private long userA;
    private long userB;
    private long eventId;

    @BeforeEach
    void setUp() throws Exception {
        TestDb.prepare();
        EventDao eventDao = new EventDao();
        try (InputStream in = getClass().getResourceAsStream("/seoul_sample.json")) {
            eventDao.upsertAll(EventParser.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).events);
        }
        AuthService auth = new AuthService();
        userA = auth.register("ra@example.com", "에이", "Test1234!", "Test1234!").getId();
        userB = auth.register("rb@example.com", "비", "Test1234!", "Test1234!").getId();
        eventId = eventDao.search(EventSearchCriteria.from(Map.of("q", "전시", "period", "all")::get)).getItems().get(0).getId();
    }

    @Test
    @DisplayName("후기 작성(Create): 한글·이모지 한줄평이 그대로 저장되고 공백은 정리된다")
    void create() throws Exception {
        Review r = reviews.create(userA, eventId, 4, "  분위기가 좋았어요 😀  ");
        assertTrue(r.getId() > 0);
        assertEquals(4, r.getRating());
        assertEquals("분위기가 좋았어요 😀", r.getComment());
        assertEquals(eventId, r.getEvent().getId());
    }

    @Test
    @DisplayName("한줄평은 비워도 된다")
    void emptyComment() throws Exception {
        assertEquals("", reviews.create(userA, eventId, 5, null).getComment());
    }

    @Test
    @DisplayName("별점이 없거나 범위(1~5) 밖이면 거부")
    void invalidRating() {
        for (Integer bad : new Integer[] {null, 0, 6, -1}) {
            ValidationException ex = assertThrows(ValidationException.class, () -> reviews.create(userA, eventId, bad, ""));
            assertTrue(ex.getErrors().containsKey("rating"), "별점 " + bad);
        }
    }

    @Test
    @DisplayName("한줄평 300자 초과는 거부, 300자는 통과")
    void commentLength() throws Exception {
        ValidationException ex = assertThrows(ValidationException.class,
                () -> reviews.create(userA, eventId, 3, "가".repeat(301)));
        assertTrue(ex.getErrors().containsKey("comment"));
        assertEquals(300, reviews.create(userA, eventId, 3, "가".repeat(300)).getComment().length());
    }

    @Test
    @DisplayName("같은 행사에 두 번 후기를 남기면 거부 (409), 없는 행사는 NotFound")
    void duplicateAndUnknown() throws Exception {
        reviews.create(userA, eventId, 4, "");
        ValidationException ex = assertThrows(ValidationException.class, () -> reviews.create(userA, eventId, 5, ""));
        assertTrue(ex.getErrors().containsKey("form"));
        reviews.create(userB, eventId, 2, ""); // 다른 사용자는 가능
        assertThrows(ResourceNotFoundException.class, () -> reviews.create(userA, 987654, 4, ""));
    }

    @Test
    @DisplayName("후기 수정(Update)과 삭제(Delete)")
    void updateAndDelete() throws Exception {
        Review r = reviews.create(userA, eventId, 3, "처음");
        Review u = reviews.update(userA, r.getId(), 5, "다시 가고 싶어요");
        assertEquals(5, u.getRating());
        assertEquals("다시 가고 싶어요", u.getComment());
        assertThrows(ValidationException.class, () -> reviews.update(userA, r.getId(), 9, ""));

        reviews.delete(userA, r.getId());
        assertTrue(reviews.list(userA).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> reviews.delete(userA, r.getId()));
    }

    @Test
    @DisplayName("다른 사용자의 후기는 조회·수정·삭제할 수 없다 (RLS 에 해당하는 user_id 격리)")
    void ownershipIsolation() throws Exception {
        Review r = reviews.create(userA, eventId, 5, "A 의 비공개 후기");
        assertTrue(reviews.list(userB).isEmpty());
        assertTrue(reviews.findForEvent(userB, eventId).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> reviews.get(userB, r.getId()));
        assertThrows(ResourceNotFoundException.class, () -> reviews.update(userB, r.getId(), 1, "탈취"));
        assertThrows(ResourceNotFoundException.class, () -> reviews.delete(userB, r.getId()));
        Review still = reviews.get(userA, r.getId());
        assertEquals(5, still.getRating());
        assertEquals("A 의 비공개 후기", still.getComment());
    }
}
