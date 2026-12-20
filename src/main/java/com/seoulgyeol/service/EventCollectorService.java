package com.seoulgyeol.service;

import com.seoulgyeol.config.AppConfig;
import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.util.DateUtil;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 데이터 수집 흐름의 중심: 외부 Open API 호출 → JSON 파싱 → DTO 변환 → MySQL 저장.
 *
 *   SeoulApiClient.fetch()  →  EventParser.parse()  →  EventDao.upsertAll()
 *   (HTTP 로 JSON 수신)        (Gson: JSON→DTO→Event)    (JDBC: INSERT … ON DUPLICATE KEY UPDATE)
 *
 * 사용자 요청 시에는 이 서비스를 거치지 않고 DB 에 저장된 데이터를 검색·정렬·필터링한다.
 */
public class EventCollectorService {
    private static final Object LOCK = new Object();

    private final PageFetcher fetcher;
    private final EventDao eventDao;

    public EventCollectorService() {
        this(new SeoulApiClient(), new EventDao());
    }

    public EventCollectorService(PageFetcher fetcher, EventDao eventDao) {
        this.fetcher = fetcher;
        this.eventDao = eventDao;
    }

    /**
     * @param force true 면 최근 수집 여부와 상관없이 다시 수집
     * 동시에 두 번 실행되지 않도록 잠근다. (사용자가 버튼을 연타해도 외부 API 를 한 번만 호출)
     */
    public SyncResult collect(boolean force) throws SeoulApiException, SQLException {
        synchronized (LOCK) {
            if (!force) {
                Optional<LocalDateTime> last = eventDao.lastSyncedAt();
                int hours = AppConfig.getInt("collect.throttle.hours", 6);
                if (last.isPresent() && Duration.between(last.get(), LocalDateTime.now()).toHours() < hours) {
                    return new SyncResult(true, 0, 0, (int) eventDao.count(),
                            "최근 " + hours + "시간 이내에 이미 수집했습니다. 현재 데이터가 최신입니다.");
                }
            }

            LocalDate cutoff = DateUtil.today().minusDays(AppConfig.getInt("collect.keep.days", 60));
            Map<String, Event> collected = new LinkedHashMap<>();
            int fetched = 0;
            int total = Integer.MAX_VALUE;

            for (int start = 1; start <= total; start += SeoulApiClient.PAGE_SIZE) {
                String json = fetcher.fetch(start, start + SeoulApiClient.PAGE_SIZE - 1);
                EventParser.Page page = EventParser.parse(json);
                total = page.totalCount;
                fetched += page.rowCount;
                for (Event e : page.events) {
                    if (!e.getEndDate().isBefore(cutoff)) {
                        collected.put(e.getExternalId(), e); // 같은 행사가 중복돼 와도 하나만
                    }
                }
                if (page.rowCount == 0) {
                    break;
                }
            }

            List<Event> events = List.copyOf(collected.values());
            int saved = eventDao.upsertAll(events);
            return new SyncResult(false, fetched, saved, total == Integer.MAX_VALUE ? 0 : total,
                    "서울시 데이터 " + fetched + "건을 확인해 행사 " + saved + "건을 저장했습니다.");
        }
    }
}
