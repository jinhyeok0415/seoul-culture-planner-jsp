package com.seoulgyeol.controller;

import com.seoulgyeol.model.Plan;
import com.seoulgyeol.model.User;
import com.seoulgyeol.service.PlanService;
import com.seoulgyeol.service.ValidationException;
import com.seoulgyeol.web.Web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * 내 일정 REST API (JSON). 로그인한 사용자만 접근하며(AuthFilter), 항상 본인 일정만 다룬다.
 *
 *   GET    /api/plans[?status=PLANNED|DONE]   목록                  200
 *   GET    /api/plans/{id}                    한 건 조회             200 / 404
 *   POST   /api/plans                         등록 {eventId, visitDate, memo}   201 / 400 / 404 / 409
 *   PUT    /api/plans/{id}                    수정 {visitDate, memo, status}    200 / 400 / 404
 *   DELETE /api/plans/{id}                    삭제                   200 / 404
 */
@WebServlet(name = "PlansApiServlet", urlPatterns = {"/api/plans", "/api/plans/*"})
public class PlansApiServlet extends HttpServlet {
    private final PlanService planService = new PlanService();

    /** 요청 본문. 보내지 않은 항목은 null. */
    static class PlanRequest {
        Long eventId;
        String visitDate;
        String memo;
        String status;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        try {
            String info = req.getPathInfo();
            if (info == null || "/".equals(info)) {
                Web.json(resp, 200, Map.of("plans", planService.list(user.getId(), req.getParameter("status"))));
                return;
            }
            long id = Web.parseId(info.substring(1));
            if (id < 0) {
                Web.error(resp, 404, "일정을 찾을 수 없습니다.");
                return;
            }
            Web.json(resp, 200, planService.get(user.getId(), id));
        } catch (PlanService.NotFoundException e) {
            Web.error(resp, 404, e.getMessage());
        } catch (SQLException e) {
            serverError(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        PlanRequest body = Web.readJson(req, PlanRequest.class);
        if (body == null || body.eventId == null) {
            Web.error(resp, 400, "요청 본문(JSON)에 eventId 가 필요합니다.");
            return;
        }
        try {
            Plan created = planService.create(user.getId(), body.eventId, body.visitDate, body.memo);
            resp.setHeader("Location", req.getContextPath() + "/api/plans/" + created.getId());
            Web.json(resp, 201, created);
        } catch (ValidationException e) {
            // 이미 담은 행사는 충돌(409), 그 외 입력 오류는 400
            Web.json(resp, e.getErrors().containsKey("form") ? 409 : 400, Map.of("error", e.getMessage(), "errors", e.getErrors()));
        } catch (PlanService.NotFoundException e) {
            Web.error(resp, 404, e.getMessage());
        } catch (SQLException e) {
            serverError(resp, e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        String info = req.getPathInfo();
        long id = info == null ? -1 : Web.parseId(info.substring(1));
        PlanRequest body = Web.readJson(req, PlanRequest.class);
        if (id < 0) {
            Web.error(resp, 404, "일정을 찾을 수 없습니다.");
            return;
        }
        if (body == null) {
            Web.error(resp, 400, "요청 본문(JSON)이 올바르지 않습니다.");
            return;
        }
        try {
            // 보내지 않은 항목은 기존 값을 유지한다.
            Plan current = planService.get(user.getId(), id);
            String visitDate = body.visitDate != null ? body.visitDate : current.getVisitDateStr();
            String memo = body.memo != null ? body.memo : current.getMemo();
            Web.json(resp, 200, planService.update(user.getId(), id, visitDate, memo, body.status));
        } catch (ValidationException e) {
            Web.json(resp, 400, Map.of("error", e.getMessage(), "errors", e.getErrors()));
        } catch (PlanService.NotFoundException e) {
            Web.error(resp, 404, e.getMessage());
        } catch (SQLException e) {
            serverError(resp, e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        String info = req.getPathInfo();
        long id = info == null ? -1 : Web.parseId(info.substring(1));
        if (id < 0) {
            Web.error(resp, 404, "일정을 찾을 수 없습니다.");
            return;
        }
        try {
            planService.delete(user.getId(), id);
            Web.json(resp, 200, Map.of("deleted", id));
        } catch (PlanService.NotFoundException e) {
            Web.error(resp, 404, e.getMessage());
        } catch (SQLException e) {
            serverError(resp, e);
        }
    }

    private void serverError(HttpServletResponse resp, SQLException e) throws IOException {
        log("일정 API DB 오류", e); // 상세 원인은 서버 로그에만 남기고 사용자에게는 일반 문구만 준다
        Web.error(resp, 500, "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
    }
}
