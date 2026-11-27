package com.gameops.common.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RequestCorrelationFilterTest {

    private final RequestCorrelationFilter filter = new RequestCorrelationFilter();

    @Test
    void generatesRequestIdAndClearsMdc() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/players");
        MockHttpServletResponse res = new MockHttpServletResponse();
        AtomicReference<String> seenInMdc = new AtomicReference<>();

        FilterChain chain = (r, s) -> seenInMdc.set(MDC.get(RequestCorrelationFilter.MDC_KEY));
        filter.doFilter(req, res, chain);

        assertThat(seenInMdc.get()).isNotBlank();
        assertThat(res.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER)).isEqualTo(seenInMdc.get());
        assertThat(MDC.get(RequestCorrelationFilter.MDC_KEY)).isNull();
    }

    @Test
    void preservesAndSanitizesIncomingRequestId() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/players");
        req.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, "req-123_abc\r\n");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, (r, s) -> {
        });

        assertThat(res.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER)).isEqualTo("req-123_abc");
    }
}
