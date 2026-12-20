package com.seoulgyeol.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.seoulgyeol.TestDb;
import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.EventSearchCriteria;
import com.seoulgyeol.model.Favorite;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("FavoriteService (찜 추가·해제, 소유자 격리, MySQL)")
class FavoriteServiceTest {

    private final FavoriteService favorites = new FavoriteService();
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
        userA = auth.register("fa@example.com", "에이", "Test1234!", "Test1234!").getId();
        userB = auth.register("fb@example.com", "비", "Test1234!", "Test1234!").getId();
        Event e = eventDao.search(EventSearchCriteria.from(Map.of("q", "전시", "period", "all")::get)).getItems().get(0);
        eventId = e.getId();
    }

    @Test
    @DisplayName("찜하면 행사 정보와 함께 조회된다")
    void addAndList() throws Exception {
        Favorite f = favorites.add(userA, eventId);
        assertTrue(f.getId() > 0);
        assertEquals(eventId, f.getEvent().getId());
        List<Favorite> list = favorites.list(userA);
        assertEquals(1, list.size());
        assertEquals("서울 한글 전시 100% 완전정복_테스트", list.get(0).getEvent().getTitle());
        assertTrue(favorites.findForEvent(userA, eventId).isPresent());
    }

    @Test
    @DisplayName("같은 행사를 두 번 찜하면 거부 (409 에 해당), 다른 사용자는 가능")
    void duplicate() throws Exception {
        favorites.add(userA, eventId);
        ValidationException ex = assertThrows(ValidationException.class, () -> favorites.add(userA, eventId));
        assertEquals("이미 찜한 행사입니다.", ex.getErrors().get("form"));
        favorites.add(userB, eventId);
        assertEquals(1, favorites.list(userB).size());
    }

    @Test
    @DisplayName("없는 행사는 찜할 수 없다")
    void unknownEvent() {
        assertThrows(ResourceNotFoundException.class, () -> favorites.add(userA, 987654));
    }

    @Test
    @DisplayName("찜 해제 후에는 목록에서 사라지고, 다시 해제하면 NotFound")
    void remove() throws Exception {
        Favorite f = favorites.add(userA, eventId);
        favorites.remove(userA, f.getId());
        assertTrue(favorites.list(userA).isEmpty());
        assertTrue(favorites.findForEvent(userA, eventId).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> favorites.remove(userA, f.getId()));
    }

    @Test
    @DisplayName("다른 사용자의 찜은 보이지 않고 해제할 수 없다")
    void ownershipIsolation() throws Exception {
        Favorite f = favorites.add(userA, eventId);
        assertTrue(favorites.list(userB).isEmpty());
        assertTrue(favorites.findForEvent(userB, eventId).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> favorites.remove(userB, f.getId()));
        assertEquals(1, favorites.list(userA).size());
    }
}
