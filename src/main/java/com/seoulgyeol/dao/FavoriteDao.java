package com.seoulgyeol.dao;

import com.seoulgyeol.config.Db;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.Favorite;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 찜 DAO. 모든 쿼리는 user_id 조건을 함께 걸어 본인 데이터만 다룬다. */
public class FavoriteDao {

    /** 이미 찜한 행사 */
    public static class DuplicateFavoriteException extends Exception {
        public DuplicateFavoriteException() {
            super("이미 찜한 행사입니다.");
        }
    }

    private static final String SELECT_WITH_EVENT = "SELECT f.id AS fav_id, f.user_id, f.event_id, f.created_at AS fav_created, e.*"
            + " FROM favorites f JOIN events e ON e.id = f.event_id";

    /** @return 새 찜의 id */
    public long insert(long userId, long eventId) throws SQLException, DuplicateFavoriteException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO favorites (user_id, event_id) VALUES (?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setLong(2, eventId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getMessage() != null && e.getMessage().contains("uk_fav_user_event")) {
                throw new DuplicateFavoriteException();
            }
            throw e;
        }
    }

    /** 내 찜 목록 (최근에 찜한 순) */
    public List<Favorite> findByUser(long userId) throws SQLException {
        List<Favorite> list = new ArrayList<>();
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_WITH_EVENT + " WHERE f.user_id = ? ORDER BY f.created_at DESC, f.id DESC")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public Optional<Favorite> findByIdAndUser(long id, long userId) throws SQLException {
        return findOne(SELECT_WITH_EVENT + " WHERE f.id = ? AND f.user_id = ?", id, userId);
    }

    public Optional<Favorite> findByUserAndEvent(long userId, long eventId) throws SQLException {
        return findOne(SELECT_WITH_EVENT + " WHERE f.user_id = ? AND f.event_id = ?", userId, eventId);
    }

    /** @return 삭제된 행이 있으면 true (남의 찜이거나 없는 찜이면 false) */
    public boolean delete(long id, long userId) throws SQLException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM favorites WHERE id = ? AND user_id = ?")) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    private Optional<Favorite> findOne(String sql, long a, long b) throws SQLException {
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, a);
            ps.setLong(2, b);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    private static Favorite map(ResultSet rs) throws SQLException {
        Favorite f = new Favorite();
        f.setId(rs.getLong("fav_id"));
        f.setUserId(rs.getLong("user_id"));
        f.setEventId(rs.getLong("event_id"));
        Timestamp c = rs.getTimestamp("fav_created");
        f.setCreatedAt(c == null ? null : c.toLocalDateTime());
        Event e = EventDao.map(rs);
        f.setEvent(e);
        return f;
    }
}
