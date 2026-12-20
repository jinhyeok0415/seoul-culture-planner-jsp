package com.seoulgyeol.filter;

import com.seoulgyeol.web.Web;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 로그인 필터: 로그인이 필요한 화면(/my/*)과 API(/api/plans, /api/sync)를 세션으로 지킨다.
 *  - 화면 요청은 로그인 화면으로 보내고(돌아올 주소를 redirect 파라미터로 전달),
 *  - API 요청은 401 JSON 으로 응답한다.
 */
public class AuthFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if (Web.currentUser(req) != null) {
            chain.doFilter(request, response);
            return;
        }

        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.startsWith("/api/")) {
            Web.error(resp, HttpServletResponse.SC_UNAUTHORIZED, "로그인이 필요합니다.");
            return;
        }
        String back = path + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
        resp.sendRedirect(req.getContextPath() + "/login?reason=protected&redirect="
                + URLEncoder.encode(back, StandardCharsets.UTF_8));
    }
}
