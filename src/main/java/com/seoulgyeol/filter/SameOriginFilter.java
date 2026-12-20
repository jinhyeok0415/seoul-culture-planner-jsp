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
import java.net.URI;

/**
 * CSRF 완화: 데이터를 바꾸는 요청(POST/PUT/DELETE)의 Origin(또는 Referer) 호스트가 이 서버와 다르면 거부한다.
 * 다른 사이트의 폼/스크립트가 로그인된 사용자의 세션으로 일정을 바꾸는 것을 막는다.
 */
public class SameOriginFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String method = req.getMethod();
        boolean unsafe = "POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method) || "PATCH".equals(method);
        if (unsafe && !sameOrigin(req)) {
            Web.error((HttpServletResponse) response, HttpServletResponse.SC_FORBIDDEN, "허용되지 않은 출처의 요청입니다.");
            return;
        }
        chain.doFilter(request, response);
    }

    static boolean sameOrigin(HttpServletRequest req) {
        String source = req.getHeader("Origin");
        if (source == null || source.isBlank() || "null".equals(source)) {
            source = req.getHeader("Referer");
        }
        if (source == null || source.isBlank()) {
            return true; // 브라우저가 아닌 클라이언트(테스트 도구 등): 세션 쿠키가 없으면 어차피 인증되지 않는다.
        }
        try {
            URI uri = URI.create(source);
            String host = req.getHeader("Host");
            if (host == null || uri.getHost() == null) {
                return false;
            }
            String requestHost = host.contains(":") ? host.substring(0, host.lastIndexOf(':')) : host;
            return uri.getHost().equalsIgnoreCase(requestHost);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
