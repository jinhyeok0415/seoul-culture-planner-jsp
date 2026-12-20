package com.seoulgyeol.dao;

import com.seoulgyeol.config.Db;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.Review;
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

/** 후기 DAO. 모든 쿼리는 user_id 조건을 함께 걸어 본인 후기만 다룬다. */
public class ReviewDao {

    /** 이미 후기를 남긴 행사 */
    public static class DuplicateReviewException extends Exception {
        public DuplicateReviewException() {
            super("이미 후기를 남긴 행사입니다.");
        }
    }

    private static final String SELECT_WITH_EVENT = "SELECT r.id AS rev_id, r.user_id, r.event_id, r.rating, r.comment,"
            + " r.created_at AS rev_created, r.updated_at AS rev_updated, e.* FROM reviews r JOIN events e ON e.id = r.event_id";

    /** @return 새 후기의 id */
    public long insert(long userId, long eventId, int rating, String comment) throws SQLException, DuplicateReviewException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO reviews (user_id, event_id, rating, comment) VALUES (?, ?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setLong(2, eventId);
            ps.setInt(3, rating);
            ps.setString(4, comment);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getMessage() != null && e.getMessage().contains("uk_rev_user_event")) {
                throw new DuplicateReviewException();
            }
            throw e;
        }
    }

    /** 내 후기 목록 (최근에 수정한 순) */
    public List<Review> findByUser(long userId) throws SQLException {
        List<Review> list = new ArrayList<>();
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_WITH_EVENT + " WHERE r.user_id = ? ORDER BY r.updated_at DESC, r.id DESC")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public Optional<Review> findByIdAndUser(long id, long userId) throws SQLException {
        return findOne(SELECT_WITH_EVENT + " WHERE r.id = ? AND r.user_id = ?", id, userId);
    }

    public Optional<Review> findByUserAndEvent(long userId, long eventId) throws SQLException {
        return findOne(SELECT_WITH_EVENT + " WHERE r.user_id = ? AND r.event_id = ?", userId, eventId);
    }

    /** @return 수정된 행이 있으면 true (남의 후기이거나 없는 후기면 false) */
    public boolean update(long id, long userId, int rating, String comment) throws SQLException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE reviews SET rating = ?, comment = ? WHERE id = ? AND user_id = ?")) {
            ps.setInt(1, rating);
            ps.setString(2, comment);
            ps.setLong(3, id);
            ps.setLong(4, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /** @return 삭제된 행이 있으면 true */
    public boolean delete(long id, long userId) throws SQLException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM reviews WHERE id = ? AND user_id = ?")) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    private Optional<Review> findOne(String sql, long a, long b) throws SQLException {
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, a);
            ps.setLong(2, b);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    private static Review map(ResultSet rs) throws SQLException {
        Review r = new Review();
        r.setId(rs.getLong("rev_id"));
        r.setUserId(rs.getLong("user_id"));
        r.setEventId(rs.getLong("event_id"));
        r.setRating(rs.getInt("rating"));
        r.setComment(rs.getString("comment"));
        Timestamp c = rs.getTimestamp("rev_created");
        r.setCreatedAt(c == null ? null : c.toLocalDateTime());
        Timestamp u = rs.getTimestamp("rev_updated");
        r.setUpdatedAt(u == null ? null : u.toLocalDateTime());
        Event e = EventDao.map(rs);
        r.setEvent(e);
        return r;
    }
}
