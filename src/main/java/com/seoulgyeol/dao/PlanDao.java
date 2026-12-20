package com.seoulgyeol.dao;

import com.seoulgyeol.config.Db;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.Plan;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 내 일정 DAO. 모든 조회·수정·삭제는 user_id 조건을 함께 걸어 "본인 데이터만" 다룬다.
 * (React 버전의 Supabase RLS 정책과 같은 역할을 DAO 가 한다.)
 */
public class PlanDao {

    /** 이미 내 일정에 담긴 행사 */
    public static class DuplicatePlanException extends Exception {
        public DuplicatePlanException() {
            super("이미 내 일정에 담긴 행사입니다.");
        }
    }

    private static final String SELECT_WITH_EVENT = "SELECT p.id AS plan_id, p.user_id, p.event_id, p.visit_date, p.memo, p.status,"
            + " p.created_at AS plan_created, p.updated_at AS plan_updated, e.* FROM plans p JOIN events e ON e.id = p.event_id";

    /** @return 새 일정의 id */
    public long insert(long userId, long eventId, LocalDate visitDate, String memo) throws SQLException, DuplicatePlanException {
        String sql = "INSERT INTO plans (user_id, event_id, visit_date, memo) VALUES (?, ?, ?, ?)";
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setLong(2, eventId);
            if (visitDate == null) {
                ps.setNull(3, Types.DATE);
            } else {
                ps.setDate(3, Date.valueOf(visitDate));
            }
            ps.setString(4, memo);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // 같은 (user_id, event_id) 가 이미 있거나, 없는 event_id (FK 위반)
            if (e.getMessage() != null && e.getMessage().contains("uk_plans_user_event")) {
                throw new DuplicatePlanException();
            }
            throw e;
        }
    }

    /** 내 일정 목록 (최근에 담은 순). status 가 null 이면 전체. */
    public List<Plan> findByUser(long userId, String status) throws SQLException {
        String sql = SELECT_WITH_EVENT + " WHERE p.user_id = ?" + (status == null ? "" : " AND p.status = ?")
                + " ORDER BY p.created_at DESC, p.id DESC";
        List<Plan> list = new ArrayList<>();
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, userId);
            if (status != null) {
                ps.setString(2, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public Optional<Plan> findByIdAndUser(long id, long userId) throws SQLException {
        return findOne(SELECT_WITH_EVENT + " WHERE p.id = ? AND p.user_id = ?", id, userId);
    }

    public Optional<Plan> findByUserAndEvent(long userId, long eventId) throws SQLException {
        return findOne(SELECT_WITH_EVENT + " WHERE p.user_id = ? AND p.event_id = ?", userId, eventId);
    }

    /** @return 수정된 행이 있으면 true (남의 일정이거나 없는 일정이면 false) */
    public boolean update(long id, long userId, LocalDate visitDate, String memo, String status) throws SQLException {
        String sql = "UPDATE plans SET visit_date = ?, memo = ?, status = ? WHERE id = ? AND user_id = ?";
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (visitDate == null) {
                ps.setNull(1, Types.DATE);
            } else {
                ps.setDate(1, Date.valueOf(visitDate));
            }
            ps.setString(2, memo);
            ps.setString(3, status);
            ps.setLong(4, id);
            ps.setLong(5, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /** @return 삭제된 행이 있으면 true (남의 일정이거나 없는 일정이면 false) */
    public boolean delete(long id, long userId) throws SQLException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM plans WHERE id = ? AND user_id = ?")) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    private Optional<Plan> findOne(String sql, long a, long b) throws SQLException {
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, a);
            ps.setLong(2, b);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    private static Plan map(ResultSet rs) throws SQLException {
        Plan p = new Plan();
        p.setId(rs.getLong("plan_id"));
        p.setUserId(rs.getLong("user_id"));
        p.setEventId(rs.getLong("event_id"));
        Date vd = rs.getDate("visit_date");
        p.setVisitDate(vd == null ? null : vd.toLocalDate());
        p.setMemo(rs.getString("memo"));
        p.setStatus(rs.getString("status"));
        Timestamp c = rs.getTimestamp("plan_created");
        p.setCreatedAt(c == null ? null : c.toLocalDateTime());
        Timestamp u = rs.getTimestamp("plan_updated");
        p.setUpdatedAt(u == null ? null : u.toLocalDateTime());
        Event e = EventDao.map(rs);
        p.setEvent(e);
        return p;
    }
}
