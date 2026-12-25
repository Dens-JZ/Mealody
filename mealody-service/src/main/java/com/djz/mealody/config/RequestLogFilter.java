package com.djz.mealody.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** 简易请求日志：记录每个 /api 请求的方法、路径、状态码与耗时（静态图片不记录） */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLogFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        try {
            chain.doFilter(req, resp);
        } finally {
            String uri = req.getRequestURI();
            if (uri != null && uri.startsWith("/api/")) {
                long cost = System.currentTimeMillis() - start;
                int status = resp.getStatus();
                if (status >= 500) {
                    log.error("{} {} -> {} ({} ms)", req.getMethod(), uri, status, cost);
                } else if (status >= 400) {
                    log.warn("{} {} -> {} ({} ms)", req.getMethod(), uri, status, cost);
                } else {
                    log.info("{} {} -> {} ({} ms)", req.getMethod(), uri, status, cost);
                }
            }
        }
    }
}
