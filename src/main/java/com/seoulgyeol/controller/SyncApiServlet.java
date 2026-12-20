package com.seoulgyeol.controller;

import com.seoulgyeol.service.EventCollectorService;
import com.seoulgyeol.service.SeoulApiException;
import com.seoulgyeol.service.SyncResult;
import com.seoulgyeol.web.Web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * 서울 API 수집 실행 (로그인한 사용자만, AuthFilter).
 *   POST /api/sync[?force=1]  → 외부 API 호출 → 파싱 → MySQL 저장, 결과 요약 JSON 반환
 */
@WebServlet(name = "SyncApiServlet", urlPatterns = {"/api/sync"})
public class SyncApiServlet extends HttpServlet {
    private final EventCollectorService collector = new EventCollectorService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            SyncResult result = collector.collect("1".equals(req.getParameter("force")));
            Web.json(resp, 200, result);
        } catch (SeoulApiException e) {
            log("서울 API 수집 실패", e);
            Web.error(resp, 502, "최신 데이터를 가져오지 못했습니다. " + e.getMessage());
        } catch (SQLException e) {
            log("수집 데이터 저장 실패", e);
            Web.error(resp, 500, "수집한 데이터를 저장하지 못했습니다.");
        }
    }
}
