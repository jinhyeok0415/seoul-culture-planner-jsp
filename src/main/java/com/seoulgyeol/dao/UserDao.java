package com.seoulgyeol.dao;

import com.seoulgyeol.config.Db;
import com.seoulgyeol.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

/** 회원 DAO. */
public class UserDao {

    /** 이미 가입된 이메일 */
    public static class DuplicateEmailException extends Exception {
        public DuplicateEmailException() {
            super("이미 가입된 이메일입니다. 로그인해 주세요.");
        }
    }

    /** @return 새 회원의 id. 이메일 중복이면 DuplicateEmailException. */
    public long insert(String email, String passwordHash, String nickname) throws SQLException, DuplicateEmailException {
        String sql = "INSERT INTO users (email, password_hash, nickname) VALUES (?, ?, ?)";
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, email);
            ps.setString(2, passwordHash);
            ps.setString(3, nickname);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new DuplicateEmailException();
        }
    }

    public Optional<User> findByEmail(String email) throws SQLException {
        return findOne("SELECT * FROM users WHERE email = ?", email);
    }

    public Optional<User> findById(long id) throws SQLException {
        return findOne("SELECT * FROM users WHERE id = ?", id);
    }

    private Optional<User> findOne(String sql, Object param) throws SQLException {
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (param instanceof Long) {
                ps.setLong(1, (Long) param);
            } else {
                ps.setString(1, (String) param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setNickname(rs.getString("nickname"));
        Timestamp ts = rs.getTimestamp("created_at");
        u.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
        return u;
    }
}
