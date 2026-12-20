package com.seoulgyeol.controller;

import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.User;
import com.seoulgyeol.service.FavoriteService;
import com.seoulgyeol.service.PlanService;
import com.seoulgyeol.service.ReviewService;
import com.seoulgyeol.web.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

/** 행사 상세. 로그인한 사용자라면 이 행사가 이미 내 일정에 담겨 있는지도 함께 조회한다. */
@WebServlet(name = "EventDetailServlet", urlPatterns = {"/events/detail"})
public class EventDetailServlet extends HttpServlet {
    private final EventDao eventDao = new EventDao();
    private final PlanService planService = new PlanService();
    private final FavoriteService favoriteService = new FavoriteService();
    private final ReviewService reviewService = new ReviewService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id = Web.parseId(req.getParameter("id"));
        if (id < 0) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            Optional<Event> event = eventDao.findById(id);
            if (event.isEmpty()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            req.setAttribute("event", event.get());
            User user = Web.currentUser(req);
            if (user != null) {
                req.setAttribute("plan", planService.findForEvent(user.getId(), id).orElse(null));
                req.setAttribute("favorite", favoriteService.findForEvent(user.getId(), id).orElse(null));
                req.setAttribute("review", reviewService.findForEvent(user.getId(), id).orElse(null));
            }
        } catch (SQLException e) {
            log("행사 상세 조회 실패", e);
            req.setAttribute("loadError", "행사 정보를 불러오지 못했습니다.");
        }
        Web.render(req, resp, "events/detail");
    }
}
