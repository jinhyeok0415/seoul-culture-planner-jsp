package com.seoulgyeol.service;

import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.dao.PlanDao;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.Plan;
import com.seoulgyeol.util.DateUtil;
import com.seoulgyeol.util.Validators;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 내 일정 CRUD 비즈니스 로직: 입력 검증 + 소유자 확인 + DAO 호출. */
public class PlanService {

    /** 일정이 없거나 남의 일정 (두 경우를 구분하지 않는다) */
    public static class NotFoundException extends Exception {
        public NotFoundException(String message) {
            super(message);
        }
    }

    private final PlanDao planDao;
    private final EventDao eventDao;

    public PlanService() {
        this(new PlanDao(), new EventDao());
    }

    public PlanService(PlanDao planDao, EventDao eventDao) {
        this.planDao = planDao;
        this.eventDao = eventDao;
    }

    public List<Plan> list(long userId, String status) throws SQLException {
        return planDao.findByUser(userId, Plan.isValidStatus(status) ? status : null);
    }

    /** 내 일정 한 건 (남의 일정이면 없는 것으로 취급) */
    public Plan get(long userId, long planId) throws NotFoundException, SQLException {
        return planDao.findByIdAndUser(planId, userId).orElseThrow(() -> new NotFoundException("일정을 찾을 수 없습니다."));
    }

    public Optional<Plan> findForEvent(long userId, long eventId) throws SQLException {
        return planDao.findByUserAndEvent(userId, eventId);
    }

    public Plan create(long userId, long eventId, String visitDate, String memo)
            throws ValidationException, NotFoundException, SQLException {
        Event event = eventDao.findById(eventId).orElseThrow(() -> new NotFoundException("행사를 찾을 수 없습니다."));
        LocalDate date = validate(visitDate, memo, event);
        try {
            long id = planDao.insert(userId, eventId, date, trim(memo));
            return planDao.findByIdAndUser(id, userId).orElseThrow(() -> new SQLException("저장한 일정을 다시 읽지 못했습니다."));
        } catch (PlanDao.DuplicatePlanException e) {
            throw new ValidationException("form", e.getMessage());
        }
    }

    /** 방문일·메모·상태를 수정한다. status 가 null 이면 기존 상태를 유지. */
    public Plan update(long userId, long planId, String visitDate, String memo, String status)
            throws ValidationException, NotFoundException, SQLException {
        Plan current = planDao.findByIdAndUser(planId, userId).orElseThrow(() -> new NotFoundException("일정을 찾을 수 없습니다."));
        if (status != null && !Plan.isValidStatus(status)) {
            throw new ValidationException("status", "상태 값이 올바르지 않습니다.");
        }
        LocalDate date = validate(visitDate, memo, current.getEvent());
        String newStatus = status == null ? current.getStatus() : status;
        if (!planDao.update(planId, userId, date, trim(memo), newStatus)) {
            throw new NotFoundException("일정을 찾을 수 없습니다.");
        }
        return planDao.findByIdAndUser(planId, userId).orElseThrow(() -> new NotFoundException("일정을 찾을 수 없습니다."));
    }

    public void delete(long userId, long planId) throws NotFoundException, SQLException {
        if (!planDao.delete(planId, userId)) {
            throw new NotFoundException("일정을 찾을 수 없습니다.");
        }
    }

    private static LocalDate validate(String visitDate, String memo, Event event) throws ValidationException {
        Map<String, String> errors = new LinkedHashMap<>();
        String dateErr = Validators.visitDate(visitDate, event);
        if (!dateErr.isEmpty()) {
            errors.put("visitDate", dateErr);
        }
        String memoErr = Validators.memo(memo);
        if (!memoErr.isEmpty()) {
            errors.put("memo", memoErr);
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return visitDate == null || visitDate.isBlank() ? null : DateUtil.parseOrNull(visitDate.trim());
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
