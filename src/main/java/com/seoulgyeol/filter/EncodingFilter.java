package com.seoulgyeol.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.io.IOException;

/**
 * 인코딩 필터: 모든 요청/응답을 UTF-8 로 맞춘다. (한글 검색어·메모가 깨지지 않게)
 * 다른 필터/서블릿보다 먼저 실행되어야 하므로 web.xml 에서 가장 앞에 등록한다.
 */
public class EncodingFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain) throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        chain.doFilter(req, resp);
    }
}
