package com.seoulgyeol.dao;

import com.seoulgyeol.config.Db;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.EventSearchCriteria;
import com.seoulgyeol.model.PageResult;
import com.seoulgyeol.util.DateUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 행사 DAO. 모든 SQL 은 PreparedStatement 로 작성하고, 연결·문장·결과는 try-with-resources 로 닫는다.
 * 사용자 입력(검색어 등)은 절대 SQL 문자열에 이어 붙이지 않고 ? 바인딩만 쓴다.
 */
public class EventDao {

    private static final String UPSERT = "INSERT INTO events (external_id, category, district, title, start_date, end_date, place,"
            + " org_name, target, fee_text, is_free, image_url, link_url, lat, lng, run_time, performer, program, description, synced_at)"
            + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,NOW())"
            + " ON DUPLICATE KEY UPDATE category=VALUES(category), district=VALUES(district), title=VALUES(title),"
            + " start_date=VALUES(start_date), end_date=VALUES(end_date), place=VALUES(place), org_name=VALUES(org_name),"
            + " target=VALUES(target), fee_text=VALUES(fee_text), is_free=VALUES(is_free), image_url=VALUES(image_url),"
            + " link_url=VALUES(link_url), lat=VALUES(lat), lng=VALUES(lng), run_time=VALUES(run_time),"
            + " performer=VALUES(performer), program=VALUES(program), description=VALUES(description), synced_at=NOW()";

    /** API 에서 변환한 행사들을 한 트랜잭션으로 저장한다. 이미 있으면(external_id) 갱신. @return 처리한 건수 */
    public int upsertAll(List<Event> events) throws SQLException {
        if (events.isEmpty()) {
            return 0;
        }
        try (Connection con = Db.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(UPSERT)) {
                int n = 0;
                for (Event e : events) {
                    int i = 1;
                    ps.setString(i++, e.getExternalId());
                    ps.setString(i++, e.getCategory());
                    ps.setString(i++, e.getDistrict());
                    ps.setString(i++, e.getTitle());
                    ps.setDate(i++, Date.valueOf(e.getStartDate()));
                    ps.setDate(i++, Date.valueOf(e.getEndDate()));
                    ps.setString(i++, e.getPlace());
                    ps.setString(i++, e.getOrgName());
                    ps.setString(i++, e.getTarget());
                    ps.setString(i++, e.getFeeText());
                    ps.setBoolean(i++, e.isFree());
                    ps.setString(i++, e.getImageUrl());
                    ps.setString(i++, e.getLinkUrl());
                    setDouble(ps, i++, e.getLat());
                    setDouble(ps, i++, e.getLng());
                    ps.setString(i++, e.getRunTime());
                    ps.setString(i++, e.getPerformer());
                    ps.setString(i++, e.getProgram());
                    ps.setString(i, e.getDescription());
                    ps.addBatch();
                    n++;
                }
                ps.executeBatch();
                con.commit();
                return n;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    /** 조건에 맞는 행사 한 페이지 + 전체 건수 (검색·필터·정렬·페이지네이션을 모두 DB 에서 처리). */
    public PageResult<Event> search(EventSearchCriteria c) throws SQLException {
        List<Object> params = new ArrayList<>();
        String where = buildWhere(c, params);

        try (Connection con = Db.getConnection()) {
            long total;
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM events" + where)) {
                bind(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }

            List<Event> items = new ArrayList<>();
            // ORDER BY 는 EventSearchCriteria 의 화이트리스트 값만 들어온다.
            String sql = "SELECT * FROM events" + where + " ORDER BY " + c.getOrderBy() + " LIMIT ? OFFSET ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                List<Object> withPaging = new ArrayList<>(params);
                withPaging.add(c.getPageSize());
                withPaging.add(c.getOffset());
                bind(ps, withPaging);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(map(rs));
                    }
                }
            }
            return new PageResult<>(items, total, c.getPage(), c.getPageSize());
        }
    }

    static String buildWhere(EventSearchCriteria c, List<Object> params) {
        StringBuilder w = new StringBuilder(" WHERE 1=1");
        LocalDate today = DateUtil.today();

        if (!c.getQ().isEmpty()) {
            String like = "%" + escapeLike(c.getQ()) + "%";
            w.append(" AND (title LIKE ? OR place LIKE ?)");
            params.add(like);
            params.add(like);
        }
        if (!c.getCategory().isEmpty()) {
            w.append(" AND category = ?");
            params.add(c.getCategory());
        }
        if (!c.getDistrict().isEmpty()) {
            w.append(" AND district = ?");
            params.add(c.getDistrict());
        }
        if (c.isFree()) {
            w.append(" AND is_free = 1");
        }
        switch (c.getPeriod()) {
            case "current":
                w.append(" AND end_date >= ?");
                params.add(today);
                break;
            case "ongoing":
                w.append(" AND start_date <= ? AND end_date >= ?");
                params.add(today);
                params.add(today);
                break;
            case "upcoming":
                w.append(" AND start_date > ?");
                params.add(today);
                break;
            case "ended":
                w.append(" AND end_date < ?");
                params.add(today);
                break;
            default:
                break; // all
        }
        return w.toString();
    }

    /** LIKE 와일드카드(% _)와 이스케이프 문자(\)를 문자 그대로 검색하도록 이스케이프. */
    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public Optional<Event> findById(long id) throws SQLException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM events WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public List<String> distinctValues(String column) throws SQLException {
        if (!"category".equals(column) && !"district".equals(column)) {
            throw new IllegalArgumentException("허용되지 않은 컬럼입니다: " + column);
        }
        List<String> list = new ArrayList<>();
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT DISTINCT " + column + " FROM events WHERE " + column + " <> '' ORDER BY " + column);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        }
        return list;
    }

    public long count() throws SQLException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM events");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    /** 메인 화면 통계: 진행중·예정 / 지금 진행중 / 무료 (종료되지 않은 행사 기준) */
    public long[] stats() throws SQLException {
        String sql = "SELECT SUM(end_date >= ?), SUM(start_date <= ? AND end_date >= ?), SUM(end_date >= ? AND is_free = 1) FROM events";
        LocalDate today = DateUtil.today();
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            ps.setDate(2, Date.valueOf(today));
            ps.setDate(3, Date.valueOf(today));
            ps.setDate(4, Date.valueOf(today));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3)};
            }
        }
    }

    /** 지금 진행중이면서 곧 끝나는 행사 (포스터가 있는 것만). */
    public List<Event> featured(int limit) throws SQLException {
        String sql = "SELECT * FROM events WHERE start_date <= ? AND end_date >= ? AND image_url IS NOT NULL"
                + " ORDER BY end_date ASC, id ASC LIMIT ?";
        List<Event> list = new ArrayList<>();
        LocalDate today = DateUtil.today();
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            ps.setDate(2, Date.valueOf(today));
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public Optional<LocalDateTime> lastSyncedAt() throws SQLException {
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT MAX(synced_at) FROM events");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            Timestamp ts = rs.getTimestamp(1);
            return ts == null ? Optional.empty() : Optional.of(ts.toLocalDateTime());
        }
    }

    // ── 매핑 / 바인딩 도우미 ──

    static Event map(ResultSet rs) throws SQLException {
        Event e = new Event();
        e.setId(rs.getLong("id"));
        e.setExternalId(rs.getString("external_id"));
        e.setCategory(rs.getString("category"));
        e.setDistrict(rs.getString("district"));
        e.setTitle(rs.getString("title"));
        e.setStartDate(rs.getDate("start_date").toLocalDate());
        e.setEndDate(rs.getDate("end_date").toLocalDate());
        e.setPlace(rs.getString("place"));
        e.setOrgName(rs.getString("org_name"));
        e.setTarget(rs.getString("target"));
        e.setFeeText(rs.getString("fee_text"));
        e.setFree(rs.getBoolean("is_free"));
        e.setImageUrl(rs.getString("image_url"));
        e.setLinkUrl(rs.getString("link_url"));
        double lat = rs.getDouble("lat");
        e.setLat(rs.wasNull() ? null : lat);
        double lng = rs.getDouble("lng");
        e.setLng(rs.wasNull() ? null : lng);
        e.setRunTime(rs.getString("run_time"));
        e.setPerformer(rs.getString("performer"));
        e.setProgram(rs.getString("program"));
        e.setDescription(rs.getString("description"));
        Timestamp ts = rs.getTimestamp("synced_at");
        e.setSyncedAt(ts == null ? null : ts.toLocalDateTime());
        return e;
    }

    private static void setDouble(PreparedStatement ps, int idx, Double v) throws SQLException {
        if (v == null) {
            ps.setNull(idx, Types.DOUBLE);
        } else {
            ps.setDouble(idx, v);
        }
    }

    private static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object p = params.get(i);
            if (p instanceof LocalDate) {
                ps.setDate(i + 1, Date.valueOf((LocalDate) p));
            } else if (p instanceof Integer) {
                ps.setInt(i + 1, (Integer) p);
            } else {
                ps.setString(i + 1, (String) p);
            }
        }
    }
}
