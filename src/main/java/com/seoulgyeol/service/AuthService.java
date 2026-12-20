package com.seoulgyeol.service;

import com.seoulgyeol.dao.UserDao;
import com.seoulgyeol.model.User;
import com.seoulgyeol.util.PasswordUtil;
import com.seoulgyeol.util.Validators;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** 회원가입·로그인 처리. 비밀번호는 BCrypt 로 해시해 저장하고, 로그인은 해시 비교로 확인한다. */
public class AuthService {
    /** 이메일이 없든 비밀번호가 틀리든 같은 문구를 써서 어떤 이메일이 가입돼 있는지 알려주지 않는다. */
    public static final String LOGIN_FAIL = "이메일 또는 비밀번호가 올바르지 않습니다.";

    private final UserDao userDao;

    public AuthService() {
        this(new UserDao());
    }

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User register(String email, String nickname, String password, String confirm)
            throws ValidationException, SQLException {
        Map<String, String> errors = new LinkedHashMap<>();
        put(errors, "email", Validators.email(email));
        put(errors, "nickname", Validators.nickname(nickname));
        put(errors, "password", Validators.password(password));
        put(errors, "confirm", Validators.passwordConfirm(password, confirm));
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        String normalizedEmail = email.trim().toLowerCase();
        try {
            long id = userDao.insert(normalizedEmail, PasswordUtil.hash(password), nickname.trim());
            return userDao.findById(id).orElseThrow(() -> new SQLException("가입한 회원을 다시 읽지 못했습니다."));
        } catch (UserDao.DuplicateEmailException e) {
            throw new ValidationException("email", e.getMessage());
        }
    }

    public User login(String email, String password) throws ValidationException, SQLException {
        Map<String, String> errors = new LinkedHashMap<>();
        put(errors, "email", Validators.email(email));
        if (password == null || password.isEmpty()) {
            errors.put("password", "비밀번호를 입력해 주세요.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        Optional<User> user = userDao.findByEmail(email.trim().toLowerCase());
        if (user.isEmpty() || !PasswordUtil.verify(password, user.get().getPasswordHash())) {
            throw new ValidationException("form", LOGIN_FAIL);
        }
        return user.get();
    }

    private static void put(Map<String, String> errors, String field, String message) {
        if (!message.isEmpty()) {
            errors.put(field, message);
        }
    }
}
