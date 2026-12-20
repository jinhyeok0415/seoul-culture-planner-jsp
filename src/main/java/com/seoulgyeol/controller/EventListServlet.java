package com.seoulgyeol.controller;

import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.model.EventSearchCriteria;
import com.seoulgyeol.model.PageResult;
import com.seoulgyeol.web.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * 행사 목록 (MVC 의 Controller): 요청 파라미터 → 검색 조건 검증 → DAO 로 DB 검색 → list.jsp 로 출력.
 * 검색·필터·정렬·페이지네이션을 모두 MySQL 에서 처리한다.
 */
@WebServlet(name = "EventListServlet", urlPatterns = {"/events"})
public class EventListServlet extends HttpServlet {
    private final EventDao eventDao = new EventDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        EventSearchCriteria criteria = EventSearchCriteria.from(req::getParameter);
        try {
            PageResult<?> result = eventDao.search(criteria);
            // 범위를 벗어난 페이지(예: 삭제 후 page=99)는 마지막 페이지로 보정
            if (result.isEmpty() && criteria.getPage() > 1 && result.getTotal() > 0) {
                criteria.setPage(result.getTotalPages());
                result = eventDao.search(criteria);
            }
            req.setAttribute("result", result);
            req.setAttribute("categories", eventDao.distinctValues("category"));
            req.setAttribute("districts", eventDao.distinctValues("district"));
        } catch (SQLException e) {
            log("행사 목록 조회 실패", e);
            req.setAttribute("loadError", "행사 목록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }
        req.setAttribute("criteria", criteria);
        Web.render(req, resp, "events/list");
    }
}
