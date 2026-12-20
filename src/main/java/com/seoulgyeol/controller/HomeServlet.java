package com.seoulgyeol.controller;

import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.web.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/** 메인 화면: DB 에 저장된 실데이터로 통계와 곧 끝나는 행사를 보여준다. */
@WebServlet(name = "HomeServlet", urlPatterns = {""})
public class HomeServlet extends HttpServlet {
    private final EventDao eventDao = new EventDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long[] stats = eventDao.stats();
            req.setAttribute("statCurrent", stats[0]);
            req.setAttribute("statOngoing", stats[1]);
            req.setAttribute("statFree", stats[2]);
            req.setAttribute("featured", eventDao.featured(3));
        } catch (SQLException e) {
            log("메인 화면 데이터 조회 실패", e);
            req.setAttribute("loadError", "행사 정보를 불러오지 못했습니다. DB 연결을 확인해 주세요.");
        }
        Web.render(req, resp, "home");
    }
}
