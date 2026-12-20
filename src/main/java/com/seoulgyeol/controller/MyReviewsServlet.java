package com.seoulgyeol.controller;

import com.seoulgyeol.model.User;
import com.seoulgyeol.service.ReviewService;
import com.seoulgyeol.web.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/** 내 후기 화면 (AuthFilter 가 로그인한 사용자만 통과시킨다). 수정·삭제는 화면의 JavaScript 가 REST API 로 호출한다. */
@WebServlet(name = "MyReviewsServlet", urlPatterns = {"/my/reviews"})
public class MyReviewsServlet extends HttpServlet {
    private final ReviewService reviewService = new ReviewService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = Web.currentUser(req);
        try {
            req.setAttribute("reviews", reviewService.list(user.getId()));
        } catch (SQLException e) {
            log("내 후기 조회 실패", e);
            req.setAttribute("loadError", "내 후기를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }
        Web.render(req, resp, "my/reviews");
    }
}
