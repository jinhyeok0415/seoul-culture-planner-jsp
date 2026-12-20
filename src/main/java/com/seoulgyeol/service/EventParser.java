package com.seoulgyeol.service;

import com.google.gson.JsonSyntaxException;
import com.seoulgyeol.dto.SeoulApiResponse;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.util.DateUtil;
import com.seoulgyeol.util.JsonUtil;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JSON 문자열 → DTO(SeoulApiResponse) → 모델(Event) 변환.
 * 네트워크/DB 와 무관한 순수 변환이라 JUnit 으로 바로 검증한다.
 */
public final class EventParser {
    /** API 에는 고유 ID 가 없어서 상세 주소(HMPG_ADDR)의 cultcode 를 external_id 로 쓴다. */
    private static final Pattern CULTCODE = Pattern.compile("cultcode=(\\d+)");

    private EventParser() {
    }

    /** 한 페이지 분량의 변환 결과. */
    public static class Page {
        public final int totalCount;
        public final int rowCount;
        public final List<Event> events;

        Page(int totalCount, int rowCount, List<Event> events) {
            this.totalCount = totalCount;
            this.rowCount = rowCount;
            this.events = events;
        }
    }

    public static Page parse(String json) throws SeoulApiException {
        SeoulApiResponse res;
        try {
            res = JsonUtil.GSON.fromJson(json, SeoulApiResponse.class);
        } catch (JsonSyntaxException e) {
            throw new SeoulApiException("서울 API 응답을 해석하지 못했습니다.", e);
        }
        if (res == null) {
            throw new SeoulApiException("서울 API 응답이 비어 있습니다.");
        }
        if (res.info == null) {
            // 최상위 RESULT: INFO-200 은 '데이터 없음', 그 외는 인증키 오류 등
            if (res.result != null && "INFO-200".equals(res.result.code)) {
                return new Page(0, 0, List.of());
            }
            String msg = res.result != null && res.result.message != null ? res.result.message : "알 수 없는 응답";
            throw new SeoulApiException("서울 API 오류: " + msg);
        }
        if (res.info.result != null && !"INFO-000".equals(res.info.result.code)) {
            throw new SeoulApiException("서울 API 오류: " + res.info.result.message);
        }

        List<SeoulApiResponse.Row> rows = res.info.row == null ? List.of() : res.info.row;
        List<Event> events = new ArrayList<>(rows.size());
        for (SeoulApiResponse.Row row : rows) {
            Event e = toEvent(row);
            if (e != null) {
                events.add(e);
            }
        }
        return new Page(res.info.totalCount, rows.size(), events);
    }

    /** 필수 값(고유 ID, 제목, 시작/종료일)이 없는 행은 버리고 null 을 돌려준다. */
    public static Event toEvent(SeoulApiResponse.Row r) {
        if (r == null) {
            return null;
        }
        String externalId = null;
        if (r.homepage != null) {
            Matcher m = CULTCODE.matcher(r.homepage);
            if (m.find()) {
                externalId = m.group(1);
            }
        }
        LocalDate start = parseDate(r.startDate);
        LocalDate end = parseDate(r.endDate);
        if (externalId == null || start == null || end == null || r.title == null || r.title.isBlank()) {
            return null;
        }

        Event e = new Event();
        e.setExternalId(externalId);
        e.setCategory(nz(r.category));
        e.setDistrict(nz(r.district));
        e.setTitle(r.title.trim());
        e.setStartDate(start);
        e.setEndDate(end.isBefore(start) ? start : end);
        e.setPlace(nz(r.place).trim());
        e.setOrgName(nz(r.orgName));
        e.setTarget(nz(r.target).trim());
        e.setFeeText(nz(r.fee));
        e.setFree("무료".equals(r.isFree));
        e.setImageUrl(blankToNull(r.mainImg));
        e.setLinkUrl(blankToNull(r.orgLink) != null ? r.orgLink : blankToNull(r.homepage));
        e.setLat(parseCoord(r.lat));
        e.setLng(parseCoord(r.lot));
        e.setRunTime(nz(r.proTime));
        e.setPerformer(nz(r.player));
        e.setProgram(nz(r.program));
        e.setDescription(nz(r.etcDesc));
        return e;
    }

    /** "2027-02-14 00:00:00.0" → 2027-02-14 */
    static LocalDate parseDate(String s) {
        if (s == null || s.length() < 10) {
            return null;
        }
        return DateUtil.parseOrNull(s.substring(0, 10));
    }

    private static Double parseCoord(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            double d = Double.parseDouble(s.trim());
            return d == 0 ? null : d;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
