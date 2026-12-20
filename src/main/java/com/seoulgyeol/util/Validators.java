package com.seoulgyeol.util;

import com.seoulgyeol.model.Event;
import java.time.LocalDate;
import java.util.regex.Pattern;

/** 입력값 검증. 오류가 있으면 사용자 안내 문구를, 없으면 빈 문자열("")을 돌려준다. (React 버전과 같은 규칙) */
public final class Validators {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    public static final int MEMO_MAX = 500;

    private Validators() {
    }

    public static String email(String v) {
        String s = v == null ? "" : v.trim();
        if (s.isEmpty()) {
            return "이메일을 입력해 주세요.";
        }
        if (s.length() > 190 || !EMAIL.matcher(s).matches()) {
            return "올바른 이메일 형식이 아닙니다. (예: name@example.com)";
        }
        return "";
    }

    public static String password(String v) {
        if (v == null || v.isEmpty()) {
            return "비밀번호를 입력해 주세요.";
        }
        if (v.length() < 8) {
            return "비밀번호는 8자 이상이어야 합니다.";
        }
        if (v.length() > 72) {
            return "비밀번호는 72자 이하여야 합니다.";
        }
        if (!v.matches(".*[A-Za-z].*") || !v.matches(".*\\d.*")) {
            return "비밀번호는 영문과 숫자를 모두 포함해야 합니다.";
        }
        return "";
    }

    public static String passwordConfirm(String password, String confirm) {
        if (confirm == null || confirm.isEmpty()) {
            return "비밀번호 확인을 입력해 주세요.";
        }
        if (!confirm.equals(password)) {
            return "비밀번호가 일치하지 않습니다.";
        }
        return "";
    }

    public static String nickname(String v) {
        String s = v == null ? "" : v.trim();
        if (s.isEmpty()) {
            return "닉네임을 입력해 주세요.";
        }
        if (s.codePointCount(0, s.length()) > 20) {
            return "닉네임은 20자 이하로 입력해 주세요.";
        }
        return "";
    }

    public static String memo(String v) {
        int len = v == null ? 0 : v.codePointCount(0, v.length());
        return len > MEMO_MAX ? "메모는 " + MEMO_MAX + "자 이하로 입력해 주세요. (현재 " + len + "자)" : "";
    }

    public static final int REVIEW_MAX = 300;

    /** 후기 별점은 1~5 정수여야 한다. */
    public static String rating(Integer v) {
        return v == null || v < 1 || v > 5 ? "별점을 1~5점 중에서 선택해 주세요." : "";
    }

    public static String reviewComment(String v) {
        int len = v == null ? 0 : v.codePointCount(0, v.length());
        return len > REVIEW_MAX ? "한줄평은 " + REVIEW_MAX + "자 이하로 입력해 주세요. (현재 " + len + "자)" : "";
    }

    /** 방문일은 비워 둘 수 있지만, 입력했다면 형식이 맞고 행사 기간 안이어야 한다. */
    public static String visitDate(String v, Event event) {
        if (v == null || v.isBlank()) {
            return "";
        }
        LocalDate d = DateUtil.parseOrNull(v.trim());
        if (d == null) {
            return "날짜 형식이 올바르지 않습니다.";
        }
        if (event != null && (d.isBefore(event.getStartDate()) || d.isAfter(event.getEndDate()))) {
            return "방문일은 행사 기간(" + event.getStartDate() + " ~ " + event.getEndDate() + ") 안이어야 합니다.";
        }
        return "";
    }
}
