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
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/** 로그인: 세션(HttpSession)에 로그인 사용자를 저장한다. */
@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (Web.currentUser(req) != null) {
            resp.sendRedirect(req.getContextPath() + Web.safeRedirect(req.getParameter("redirect"), "/events"));
            return;
        }
        req.setAttribute("redirect", Web.safeRedirect(req.getParameter("redirect"), ""));
        req.setAttribute("protectedNotice", "protected".equals(req.getParameter("reason")));
        Web.render(req, resp, "auth/login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        String redirect = Web.safeRedirect(req.getParameter("redirect"), "");
        try {
            User user = authService.login(email, req.getParameter("password"));
            startSession(req, user);
            resp.sendRedirect(req.getContextPath() + (redirect.isEmpty() ? "/events" : redirect));
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("email", email == null ? "" : email); // 비밀번호는 다시 채우지 않는다
            req.setAttribute("redirect", redirect);
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            Web.render(req, resp, "auth/login");
        } catch (SQLException e) {
            log("로그인 처리 중 DB 오류", e);
            req.setAttribute("errors", java.util.Map.of("form", "일시적인 오류로 로그인하지 못했습니다. 잠시 후 다시 시도해 주세요."));
            req.setAttribute("email", email == null ? "" : email);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            Web.render(req, resp, "auth/login");
        }
    }

    /** 로그인 성공 시 세션 ID 를 새로 발급(세션 고정 공격 방지)하고 사용자 정보를 저장한다. */
    static void startSession(HttpServletRequest req, User user) {
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = req.getSession(true);
        User safe = new User();
        safe.setId(user.getId());
        safe.setEmail(user.getEmail());
        safe.setNickname(user.getNickname());
        safe.setCreatedAt(user.getCreatedAt()); // 비밀번호 해시는 세션에 담지 않는다
        session.setAttribute(Web.SESSION_USER, safe);
    }
}
