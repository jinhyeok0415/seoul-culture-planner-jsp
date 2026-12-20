package com.seoulgyeol.util;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** 날짜 유틸. 서비스 기준 시간대는 한국(Asia/Seoul). */
public final class DateUtil {
    public static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private DateUtil() {
    }

    public static LocalDate today() {
        return LocalDate.now(SEOUL);
    }

    /** ended / upcoming / ongoing */
    public static String eventStatus(LocalDate start, LocalDate end, LocalDate today) {
        if (end != null && end.isBefore(today)) {
            return "ended";
        }
        if (start != null && start.isAfter(today)) {
            return "upcoming";
        }
        return "ongoing";
    }

    public static String periodText(LocalDate start, LocalDate end) {
        if (start == null) {
            return "";
        }
        String s = start.toString().replace('-', '.');
        if (end == null || start.equals(end)) {
            return s;
        }
        return s + " ~ " + end.toString().replace('-', '.');
    }

    public static long daysBetween(LocalDate from, LocalDate to) {
        return to == null ? 0 : ChronoUnit.DAYS.between(from, to);
    }

    /** 'yyyy-MM-dd' 문자열을 날짜로. 형식이 틀리거나 비어 있으면 null. */
    public static LocalDate parseOrNull(String s) {
        if (s == null || !s.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return null;
        }
        try {
            return LocalDate.parse(s);
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }
}
