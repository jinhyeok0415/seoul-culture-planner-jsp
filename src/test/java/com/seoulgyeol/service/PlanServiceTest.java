package com.seoulgyeol.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.seoulgyeol.TestDb;
import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.EventSearchCriteria;
import com.seoulgyeol.model.Plan;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("PlanService (내 일정 CRUD, 소유자 격리, MySQL)")
class PlanServiceTest {

    private final PlanService plans = new PlanService();
    private long userA;
    private long userB;
    private long eventId;      // 2026-12-01 ~ 2027-01-31
    private long otherEventId; // 2026-12-20 하루

    @BeforeEach
    void setUp() throws Exception {
        TestDb.prepare();
        EventDao eventDao = new EventDao();
        try (InputStream in = getClass().getResourceAsStream("/seoul_sample.json")) {
            eventDao.upsertAll(EventParser.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).events);
        }
        AuthService auth = new AuthService();
        userA = auth.register("a@example.com", "에이", "Test1234!", "Test1234!").getId();
        userB = auth.register("b@example.com", "비", "Test1234!", "Test1234!").getId();
        eventId = findEvent(eventDao, "전시").getId();
        otherEventId = findEvent(eventDao, "윌로우").getId();
    }

    private static Event findEvent(EventDao dao, String q) throws Exception {
        return dao.search(EventSearchCriteria.from(Map.of("q", q, "period", "all")::get)).getItems().get(0);
    }

    @Test
    @DisplayName("일정 등록(Create): 한글·이모지 메모가 그대로 저장된다")
    void create() throws Exception {
        Plan p = plans.create(userA, eventId, "2026-12-25", "  친구와 함께 😀 한글 메모  ");
        assertTrue(p.getId() > 0);
        assertEquals(Plan.PLANNED, p.getStatus());
        assertEquals(LocalDate.of(2026, 12, 25), p.getVisitDate());
        assertEquals("친구와 함께 😀 한글 메모", p.getMemo());
        assertEquals(eventId, p.getEvent().getId());
    }

    @Test
    @DisplayName("방문일은 비워도 된다")
    void createWithoutDate() throws Exception {
        Plan p = plans.create(userA, eventId, "", "");
        assertNull(p.getVisitDate());
    }

    @Test
    @DisplayName("같은 행사를 두 번 담으면 거부 (409 에 해당)")
    void duplicate() throws Exception {
        plans.create(userA, eventId, "2026-12-25", "");
        ValidationException ex = assertThrows(ValidationException.class,
                () -> plans.create(userA, eventId, "2026-12-26", ""));
        assertTrue(ex.getErrors().containsKey("form"));
        // 다른 사용자는 같은 행사를 담을 수 있다
        plans.create(userB, eventId, "2026-12-26", "");
    }

    @Test
    @DisplayName("행사 기간 밖 날짜·잘못된 형식·500자 초과 메모는 거부")
    void invalidInputs() {
        assertTrue(assertThrows(ValidationException.class,
                () -> plans.create(userA, eventId, "2025-01-01", "")).getErrors().containsKey("visitDate"));
        assertTrue(assertThrows(ValidationException.class,
                () -> plans.create(userA, eventId, "내일", "")).getErrors().containsKey("visitDate"));
        assertTrue(assertThrows(ValidationException.class,
                () -> plans.create(userA, eventId, "2026-12-25", "가".repeat(501))).getErrors().containsKey("memo"));
    }

    @Test
    @DisplayName("없는 행사는 NotFound")
    void unknownEvent() {
        assertThrows(PlanService.NotFoundException.class, () -> plans.create(userA, 987654, "", ""));
    }

    @Test
    @DisplayName("목록(Read): 내 일정만 보이고 상태로 거를 수 있다")
    void listAndFilter() throws Exception {
        Plan p1 = plans.create(userA, eventId, "2026-12-25", "");
        plans.create(userA, otherEventId, "2026-12-20", "");
        plans.create(userB, eventId, "2026-12-26", "B 의 일정");
        plans.update(userA, p1.getId(), "2026-12-25", "", Plan.DONE);

        assertEquals(2, plans.list(userA, null).size());
        assertEquals(1, plans.list(userA, Plan.DONE).size());
        assertEquals(1, plans.list(userA, Plan.PLANNED).size());
        List<Plan> b = plans.list(userB, null);
        assertEquals(1, b.size());
        assertEquals("B 의 일정", b.get(0).getMemo());
    }

    @Test
    @DisplayName("수정(Update): 메모·방문일·상태 변경, 잘못된 상태는 거부")
    void update() throws Exception {
        Plan p = plans.create(userA, eventId, "2026-12-25", "처음");
        Plan u = plans.update(userA, p.getId(), "2026-12-30", "수정된 메모 ✔", Plan.DONE);
        assertEquals("수정된 메모 ✔", u.getMemo());
        assertEquals(LocalDate.of(2026, 12, 30), u.getVisitDate());
        assertEquals(Plan.DONE, u.getStatus());

        ValidationException ex = assertThrows(ValidationException.class,
                () -> plans.update(userA, p.getId(), "2026-12-30", "", "HACKED"));
        assertTrue(ex.getErrors().containsKey("status"));
    }

    @Test
    @DisplayName("삭제(Delete) 후에는 조회되지 않고, 다시 삭제하면 NotFound")
    void delete() throws Exception {
        Plan p = plans.create(userA, eventId, "", "");
        plans.delete(userA, p.getId());
        assertTrue(plans.list(userA, null).isEmpty());
        assertThrows(PlanService.NotFoundException.class, () -> plans.delete(userA, p.getId()));
    }

    @Test
    @DisplayName("다른 사용자의 일정은 조회·수정·삭제할 수 없다 (RLS 에 해당하는 user_id 격리)")
    void ownershipIsolation() throws Exception {
        Plan p = plans.create(userA, eventId, "2026-12-25", "A 의 비공개 메모");
        assertThrows(PlanService.NotFoundException.class, () -> plans.get(userB, p.getId()));
        assertThrows(PlanService.NotFoundException.class,
                () -> plans.update(userB, p.getId(), "2026-12-25", "탈취", Plan.DONE));
        assertThrows(PlanService.NotFoundException.class, () -> plans.delete(userB, p.getId()));
        // A 의 데이터는 그대로
        Plan still = plans.get(userA, p.getId());
        assertEquals("A 의 비공개 메모", still.getMemo());
        assertEquals(Plan.PLANNED, still.getStatus());
    }
}
