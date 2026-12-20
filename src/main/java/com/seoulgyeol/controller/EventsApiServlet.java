package com.seoulgyeol.controller;

import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.model.Event;
import com.seoulgyeol.model.EventSearchCriteria;
import com.seoulgyeol.model.PageResult;
import com.seoulgyeol.web.Web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 행사 조회 REST API (공개, GET 전용).
 *   GET /api/events?q=&category=&district=&free=1&period=&sort=&page=   검색 결과 한 페이지
 *   GET /api/events/{id}                                               한 건
 */
@WebServlet(name = "EventsApiServlet", urlPatterns = {"/api/events", "/api/events/*"})
public class EventsApiServlet extends HttpServlet {
    private final EventDao eventDao = new EventDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String info = req.getPathInfo();
            if (info == null || "/".equals(info)) {
                PageResult<Event> page = eventDao.search(EventSearchCriteria.from(req::getParameter));
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("items", page.getItems());
                body.put("total", page.getTotal());
                body.put("page", page.getPage());
                body.put("pageSize", page.getPageSize());
                body.put("totalPages", page.getTotalPages());
                Web.json(resp, 200, body);
                return;
            }
            long id = Web.parseId(info.substring(1));
            Optional<Event> event = id < 0 ? Optional.empty() : eventDao.findById(id);
            if (event.isEmpty()) {
                Web.error(resp, 404, "행사를 찾을 수 없습니다.");
                return;
            }
            Web.json(resp, 200, event.get());
        } catch (SQLException e) {
            log("행사 API DB 오류", e);
            Web.error(resp, 500, "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
        }
    }
}
