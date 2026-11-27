package com.gameops.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Propagates or generates X-Request-Id for every HTTP request and binds it to SLF4J MDC.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCorrelationFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";
    private static final int MAX_REQUEST_ID_LEN = 128;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String requestId = resolveRequestId(request.getHeader(REQUEST_ID_HEADER));
        MDC.put(MDC_KEY, requestId);
        request.setAttribute(MDC_KEY, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

    public static String currentRequestId() {
        String mdc = MDC.get(MDC_KEY);
        return StringUtils.hasText(mdc) ? mdc : "unknown";
    }

    private static String resolveRequestId(String incoming) {
        if (!StringUtils.hasText(incoming)) {
            return UUID.randomUUID().toString();
        }
        String sanitized = incoming.trim().replaceAll("[^a-zA-Z0-9._-]", "");
        if (!StringUtils.hasText(sanitized)) {
            return UUID.randomUUID().toString();
        }
        return sanitized.length() > MAX_REQUEST_ID_LEN
                ? sanitized.substring(0, MAX_REQUEST_ID_LEN)
                : sanitized;
    }
}
