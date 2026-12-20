package com.seoulgyeol.controller;

import com.seoulgyeol.model.Favorite;
import com.seoulgyeol.model.User;
import com.seoulgyeol.service.FavoriteService;
import com.seoulgyeol.service.ResourceNotFoundException;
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
 * 찜 REST API (JSON). 로그인한 사용자만 접근하며(AuthFilter), 항상 본인 찜만 다룬다.
 *
 *   GET    /api/favorites          내 찜 목록          200
 *   POST   /api/favorites          찜 추가 {eventId}   201 / 400 / 404 / 409
 *   DELETE /api/favorites/{id}     찜 해제             200 / 404
 */
@WebServlet(name = "FavoritesApiServlet", urlPatterns = {"/api/favorites", "/api/favorites/*"})
public class FavoritesApiServlet extends HttpServlet {
    private final FavoriteService favoriteService = new FavoriteService();

    static class FavoriteRequest {
        Long eventId;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        try {
            Web.json(resp, 200, Map.of("favorites", favoriteService.list(user.getId())));
        } catch (SQLException e) {
            serverError(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = Web.currentUser(req);
        FavoriteRequest body = Web.readJson(req, FavoriteRequest.class);
        if (body == null || body.eventId == null) {
            Web.error(resp, 400, "요청 본문(JSON)에 eventId 가 필요합니다.");
            return;
        }
        try {
            Favorite created = favoriteService.add(user.getId(), body.eventId);
            resp.setHeader("Location", req.getContextPath() + "/api/favorites/" + created.getId());
            Web.json(resp, 201, created);
        } catch (ValidationException e) {
            Web.json(resp, 409, Map.of("error", e.getMessage(), "errors", e.getErrors()));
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
            Web.error(resp, 404, "찜을 찾을 수 없습니다.");
            return;
        }
        try {
            favoriteService.remove(user.getId(), id);
            Web.json(resp, 200, Map.of("deleted", id));
        } catch (ResourceNotFoundException e) {
            Web.error(resp, 404, e.getMessage());
        } catch (SQLException e) {
            serverError(resp, e);
        }
    }

    private void serverError(HttpServletResponse resp, SQLException e) throws IOException {
        log("찜 API DB 오류", e);
        Web.error(resp, 500, "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
    }
}
