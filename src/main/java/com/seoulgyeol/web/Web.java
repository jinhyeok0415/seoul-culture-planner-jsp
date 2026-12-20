package com.seoulgyeol.web;

import com.google.gson.JsonSyntaxException;
import com.seoulgyeol.model.User;
import com.seoulgyeol.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** 서블릿 공용 도우미: 세션의 로그인 사용자, JSP 포워드, JSON 응답/요청. */
public final class Web {
    public static final String SESSION_USER = "loginUser";
    private static final int MAX_BODY = 64 * 1024;

    private Web() {
    }

    /** 로그인한 사용자. 없으면 null. */
    public static User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute(SESSION_USER);
    }

    /** /WEB-INF/views/{view}.jsp 로 포워드 (뷰 파일은 URL 로 직접 접근할 수 없다) */
    public static void render(HttpServletRequest req, HttpServletResponse resp, String view) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(req, resp);
    }

    public static void json(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(JsonUtil.GSON.toJson(body));
    }

    public static void error(HttpServletResponse resp, int status, String message) throws IOException {
        json(resp, status, java.util.Map.of("error", message));
    }

    /** 요청 본문(JSON)을 객체로 읽는다. 형식이 틀리거나 너무 크면 null. */
    public static <T> T readJson(HttpServletRequest req, Class<T> type) throws IOException {
        byte[] bytes = req.getInputStream().readNBytes(MAX_BODY + 1);
        if (bytes.length == 0 || bytes.length > MAX_BODY) {
            return null;
        }
        try {
            return JsonUtil.GSON.fromJson(new String(bytes, StandardCharsets.UTF_8), type);
        } catch (JsonSyntaxException e) {
            return null;
        }
    }

    /** 로그인 후 돌아갈 주소: 같은 사이트 안의 경로만 허용한다. (오픈 리다이렉트 방지) */
    public static String safeRedirect(String target, String fallback) {
        if (target != null && target.startsWith("/") && !target.startsWith("//") && !target.contains("\\")
                && !target.contains("\r") && !target.contains("\n")) {
            return target;
        }
        return fallback;
    }

    /** URL 마지막 조각을 양의 정수 id 로. 없거나 형식이 틀리면 -1. */
    public static long parseId(String s) {
        if (s == null) {
            return -1;
        }
        try {
            long v = Long.parseLong(s.trim());
            return v > 0 ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
