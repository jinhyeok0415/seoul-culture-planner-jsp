package com.seoulgyeol.controller;

import com.seoulgyeol.model.Review;
import com.seoulgyeol.model.User;
import com.seoulgyeol.service.ResourceNotFoundException;
import com.seoulgyeol.service.ReviewService;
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
 * 후기 REST API (JSON). 로그인한 사용자만 접근하며(AuthFilter), 항상 본인 후기만 다룬다.
 *
 *   GET    /api/reviews            내 후기 목록                       200
 *   GET    /api/reviews/{id}       한 건 조회                         200 / 404
 *   POST   /api/reviews            작성 {eventId, rating, comment}    201 / 400 / 404 / 409
 *   PUT    /api/reviews/{id}       수정 {rating, comment}             200 / 400 / 404
 *   DELETE /api/reviews/{id}       삭제                               200 / 404
 */
@WebServlet(name = "ReviewsApiServlet", urlPatterns = {"/api/reviews", "/api/reviews/*"})
public class ReviewsApiServlet extends HttpServlet {
    private final ReviewService reviewService = new ReviewService();

    static class ReviewRequest {
        Long eventId;
        Integer rating;
        String comment;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        try {
            String info = req.getPathInfo();
            if (info == null || "/".equals(info)) {
                Web.json(resp, 200, Map.of("reviews", reviewService.list(user.getId())));
                return;
            }
            long id = Web.parseId(info.substring(1));
            if (id < 0) {
                Web.error(resp, 404, "후기를 찾을 수 없습니다.");
                return;
            }
            Web.json(resp, 200, reviewService.get(user.getId(), id));
        } catch (ResourceNotFoundException e) {
            Web.error(resp, 404, e.getMessage());
        } catch (SQLException e) {
            serverError(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        ReviewRequest body = Web.readJson(req, ReviewRequest.class);
        if (body == null || body.eventId == null) {
            Web.error(resp, 400, "요청 본문(JSON)에 eventId 가 필요합니다.");
            return;
        }
        try {
            Review created = reviewService.create(user.getId(), body.eventId, body.rating, body.comment);
            resp.setHeader("Location", req.getContextPath() + "/api/reviews/" + created.getId());
            Web.json(resp, 201, created);
        } catch (ValidationException e) {
            // 이미 후기를 남긴 행사는 충돌(409), 그 외 입력 오류는 400
            Web.json(resp, e.getErrors().containsKey("form") ? 409 : 400, Map.of("error", e.getMessage(), "errors", e.getErrors()));
        } catch (ResourceNotFoundException e) {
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
        if (id < 0) {
            Web.error(resp, 404, "후기를 찾을 수 없습니다.");
            return;
        }
        ReviewRequest body = Web.readJson(req, ReviewRequest.class);
        if (body == null) {
            Web.error(resp, 400, "요청 본문(JSON)이 올바르지 않습니다.");
            return;
        }
        try {
            // 보내지 않은 항목은 기존 값을 유지한다.
            Review current = reviewService.get(user.getId(), id);
            Integer rating = body.rating != null ? body.rating : Integer.valueOf(current.getRating());
            String comment = body.comment != null ? body.comment : current.getComment();
            Web.json(resp, 200, reviewService.update(user.getId(), id, rating, comment));
        } catch (ValidationException e) {
            Web.json(resp, 400, Map.of("error", e.getMessage(), "errors", e.getErrors()));
        } catch (ResourceNotFoundException e) {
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
            Web.error(resp, 404, "후기를 찾을 수 없습니다.");
            return;
        }
        try {
            reviewService.delete(user.getId(), id);
            Web.json(resp, 200, Map.of("deleted", id));
        } catch (ResourceNotFoundException e) {
            Web.error(resp, 404, e.getMessage());
        } catch (SQLException e) {
            serverError(resp, e);
        }
    }

    private void serverError(HttpServletResponse resp, SQLException e) throws IOException {
        log("후기 API DB 오류", e);
        Web.error(resp, 500, "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
    }
}
