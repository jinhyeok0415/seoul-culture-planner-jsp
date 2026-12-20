package com.seoulgyeol.controller;

import com.seoulgyeol.model.User;
import com.seoulgyeol.service.AuthService;
import com.seoulgyeol.service.ValidationException;
import com.seoulgyeol.web.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/** 회원가입: 입력 검증 → BCrypt 해시 저장 → 가입 직후 자동 로그인. */
@WebServlet(name = "SignupServlet", urlPatterns = {"/signup"})
public class SignupServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (Web.currentUser(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/events");
            return;
        }
        Web.render(req, resp, "auth/signup");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        String nickname = req.getParameter("nickname");
        try {
            User user = authService.register(email, nickname, req.getParameter("password"), req.getParameter("confirm"));
            LoginServlet.startSession(req, user);
            resp.sendRedirect(req.getContextPath() + "/events");
        } catch (ValidationException e) {
            fail(req, resp, e.getErrors(), email, nickname, HttpServletResponse.SC_BAD_REQUEST);
        } catch (SQLException e) {
            log("회원가입 처리 중 DB 오류", e);
            fail(req, resp, java.util.Map.of("form", "일시적인 오류로 가입하지 못했습니다. 잠시 후 다시 시도해 주세요."), email, nickname,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void fail(HttpServletRequest req, HttpServletResponse resp, java.util.Map<String, String> errors, String email,
                      String nickname, int status) throws ServletException, IOException {
        req.setAttribute("errors", errors);
        req.setAttribute("email", email == null ? "" : email);
        req.setAttribute("nickname", nickname == null ? "" : nickname);
        resp.setStatus(status);
        Web.render(req, resp, "auth/signup");
    }
}
