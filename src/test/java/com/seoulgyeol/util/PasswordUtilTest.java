package com.seoulgyeol.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("비밀번호 해시(BCrypt)")
class PasswordUtilTest {

    @Test
    @DisplayName("해시는 평문과 다르고 BCrypt 형식이다")
    void hashIsNotPlain() {
        String hash = PasswordUtil.hash("Test1234!");
        assertNotEquals("Test1234!", hash);
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$"));
        assertEquals(60, hash.length());
    }

    @Test
    @DisplayName("같은 비밀번호도 매번 다른 해시(솔트)가 나오지만 모두 검증된다")
    void saltedHashes() {
        String a = PasswordUtil.hash("Test1234!");
        String b = PasswordUtil.hash("Test1234!");
        assertNotEquals(a, b);
        assertTrue(PasswordUtil.verify("Test1234!", a));
        assertTrue(PasswordUtil.verify("Test1234!", b));
    }

    @Test
    @DisplayName("틀린 비밀번호는 거부한다")
    void wrongPassword() {
        String hash = PasswordUtil.hash("Test1234!");
        assertFalse(PasswordUtil.verify("test1234!", hash));
        assertFalse(PasswordUtil.verify("", hash));
    }

    @Test
    @DisplayName("한글 비밀번호도 해시·검증된다")
    void koreanPassword() {
        String hash = PasswordUtil.hash("비밀번호1234");
        assertTrue(PasswordUtil.verify("비밀번호1234", hash));
        assertFalse(PasswordUtil.verify("비밀번호1235", hash));
    }

    @Test
    @DisplayName("null·빈 값·깨진 해시는 예외 없이 false")
    void invalidInputs() {
        assertFalse(PasswordUtil.verify(null, "$2a$10$abc"));
        assertFalse(PasswordUtil.verify("x", null));
        assertFalse(PasswordUtil.verify("x", ""));
        assertFalse(PasswordUtil.verify("x", "not-a-bcrypt-hash"));
    }
}
