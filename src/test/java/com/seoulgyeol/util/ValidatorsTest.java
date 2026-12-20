package com.seoulgyeol.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.seoulgyeol.model.Event;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("입력값 검증")
class ValidatorsTest {

    @ParameterizedTest
    @ValueSource(strings = {"a@b.co", "user.name+tag@example.com", " spaced@example.com "})
    @DisplayName("올바른 이메일은 통과")
    void validEmail(String v) {
        assertEquals("", Validators.email(v));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "plain", "a@b", "@example.com", "a b@example.com"})
    @DisplayName("빈 값·형식 오류 이메일은 메시지를 돌려준다")
    void invalidEmail(String v) {
        assertFalse(Validators.email(v).isEmpty());
    }

    @Test
    @DisplayName("이메일 null 은 필수 입력 메시지")
    void nullEmail() {
        assertEquals("이메일을 입력해 주세요.", Validators.email(null));
    }

    @Test
    @DisplayName("비밀번호 규칙: 8자 이상 + 영문 + 숫자")
    void passwordRules() {
        assertEquals("", Validators.password("abcd1234"));
        assertEquals("비밀번호를 입력해 주세요.", Validators.password(""));
        assertEquals("비밀번호는 8자 이상이어야 합니다.", Validators.password("abc123"));
        assertEquals("비밀번호는 영문과 숫자를 모두 포함해야 합니다.", Validators.password("abcdefgh"));
        assertEquals("비밀번호는 영문과 숫자를 모두 포함해야 합니다.", Validators.password("12345678"));
        assertFalse(Validators.password("a1" + "x".repeat(71)).isEmpty());
    }

    @Test
    @DisplayName("비밀번호 확인은 일치해야 한다")
    void confirm() {
        assertEquals("", Validators.passwordConfirm("abcd1234", "abcd1234"));
        assertEquals("비밀번호가 일치하지 않습니다.", Validators.passwordConfirm("abcd1234", "abcd1235"));
        assertEquals("비밀번호 확인을 입력해 주세요.", Validators.passwordConfirm("abcd1234", ""));
    }

    @Test
    @DisplayName("닉네임은 한글 포함 1~20자 (이모지도 1자로 계산)")
    void nickname() {
        assertEquals("", Validators.nickname("김서울"));
        assertEquals("", Validators.nickname("가".repeat(20)));
        assertFalse(Validators.nickname("가".repeat(21)).isEmpty());
        assertEquals("", Validators.nickname("😀".repeat(20)));
        assertFalse(Validators.nickname("   ").isEmpty());
    }

    @Test
    @DisplayName("메모는 500자까지")
    void memo() {
        assertEquals("", Validators.memo(null));
        assertEquals("", Validators.memo("한".repeat(500)));
        assertEquals("메모는 500자 이하로 입력해 주세요. (현재 501자)", Validators.memo("한".repeat(501)));
    }

    @Test
    @DisplayName("후기 별점은 1~5, 한줄평은 300자까지 (이모지는 1자로 계산)")
    void review() {
        for (int ok = 1; ok <= 5; ok++) {
            assertEquals("", Validators.rating(ok));
        }
        for (Integer bad : new Integer[] {null, 0, 6, -3}) {
            assertFalse(Validators.rating(bad).isEmpty());
        }
        assertEquals("", Validators.reviewComment(null));
        assertEquals("", Validators.reviewComment("😀".repeat(300)));
        assertEquals("한줄평은 300자 이하로 입력해 주세요. (현재 301자)", Validators.reviewComment("한".repeat(301)));
    }

    @Test
    @DisplayName("방문일: 비워도 되고, 입력하면 형식과 행사 기간을 검사한다")
    void visitDate() {
        Event e = new Event();
        e.setStartDate(LocalDate.of(2026, 12, 1));
        e.setEndDate(LocalDate.of(2026, 12, 31));
        assertEquals("", Validators.visitDate("", e));
        assertEquals("", Validators.visitDate(null, e));
        assertEquals("", Validators.visitDate("2026-12-15", e));
        assertEquals("", Validators.visitDate("2026-12-01", e));
        assertEquals("", Validators.visitDate("2026-12-31", e));
        assertEquals("날짜 형식이 올바르지 않습니다.", Validators.visitDate("2026/12/15", e));
        assertEquals("날짜 형식이 올바르지 않습니다.", Validators.visitDate("2026-13-45", e));
        assertFalse(Validators.visitDate("2026-11-30", e).isEmpty());
        assertFalse(Validators.visitDate("2027-01-01", e).isEmpty());
    }
}
