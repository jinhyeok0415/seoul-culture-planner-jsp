package com.seoulgyeol.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.seoulgyeol.TestDb;
import com.seoulgyeol.dao.UserDao;
import com.seoulgyeol.model.User;
import com.seoulgyeol.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("AuthService (회원가입·로그인, MySQL)")
class AuthServiceTest {

    private final AuthService auth = new AuthService();

    @BeforeEach
    void setUp() {
        TestDb.prepare();
    }

    @Test
    @DisplayName("가입하면 비밀번호는 해시로 저장되고 이메일은 소문자로 정규화된다 (한글 닉네임)")
    void registerStoresHash() throws Exception {
        User u = auth.register(" Kim@Example.COM ", "김서울", "Test1234!", "Test1234!");
        assertTrue(u.getId() > 0);
        assertEquals("kim@example.com", u.getEmail());
        assertEquals("김서울", u.getNickname());
        assertNotEquals("Test1234!", u.getPasswordHash());
        assertTrue(PasswordUtil.verify("Test1234!", u.getPasswordHash()));
        assertEquals("김서울", new UserDao().findByEmail("kim@example.com").orElseThrow().getNickname());
    }

    @Test
    @DisplayName("같은 이메일(대소문자만 다름)로 다시 가입하면 거부")
    void duplicateEmail() throws Exception {
        auth.register("dup@example.com", "하나", "Test1234!", "Test1234!");
        ValidationException ex = assertThrows(ValidationException.class,
                () -> auth.register("DUP@example.com", "둘", "Test1234!", "Test1234!"));
        assertTrue(ex.getErrors().containsKey("email"));
    }

    @Test
    @DisplayName("빈 입력·형식 오류·비밀번호 불일치는 필드별 오류를 모두 돌려준다")
    void registerValidation() {
        ValidationException ex = assertThrows(ValidationException.class,
                () -> auth.register("", "", "short", "different"));
        assertTrue(ex.getErrors().keySet().containsAll(java.util.List.of("email", "nickname", "password", "confirm")));
    }

    @Test
    @DisplayName("올바른 계정으로 로그인")
    void loginSuccess() throws Exception {
        auth.register("login@example.com", "로그인", "Test1234!", "Test1234!");
        User u = auth.login("LOGIN@example.com", "Test1234!");
        assertEquals("로그인", u.getNickname());
    }

    @Test
    @DisplayName("잘못된 비밀번호와 없는 이메일은 같은 메시지(계정 존재 여부 노출 금지)")
    void loginFailureSameMessage() throws Exception {
        auth.register("login2@example.com", "로그인", "Test1234!", "Test1234!");
        ValidationException wrongPw = assertThrows(ValidationException.class,
                () -> auth.login("login2@example.com", "Wrong1234!"));
        ValidationException noUser = assertThrows(ValidationException.class,
                () -> auth.login("nobody@example.com", "Test1234!"));
        assertEquals(AuthService.LOGIN_FAIL, wrongPw.getErrors().get("form"));
        assertEquals(AuthService.LOGIN_FAIL, noUser.getErrors().get("form"));
    }

    @Test
    @DisplayName("로그인 빈 입력")
    void loginEmpty() {
        ValidationException ex = assertThrows(ValidationException.class, () -> auth.login("", ""));
        assertTrue(ex.getErrors().containsKey("email"));
        assertTrue(ex.getErrors().containsKey("password"));
    }
}
