package dev.kormova.common;

import dev.kormova.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {
    private final AppProperties props = new AppProperties(null, null, null, null, null, new AppProperties.RateLimit(2, 5), null);

    @Test
    void fixedWindowResetsEachMinute() {
        var t0 = Instant.parse("2026-01-01T10:00:05Z");
        var filter = new RateLimitFilter(props, Clock.fixed(t0, ZoneOffset.UTC));
        assertThat(filter.tryAcquire("k", 2)).isTrue();
        assertThat(filter.tryAcquire("k", 2)).isTrue();
        assertThat(filter.tryAcquire("k", 2)).isFalse();
        assertThat(filter.tryAcquire("other", 2)).isTrue();
        var later = new RateLimitFilter(props, Clock.fixed(t0.plusSeconds(60), ZoneOffset.UTC));
        assertThat(later.tryAcquire("k", 2)).isTrue();
    }

    @Test
    void answers429WithProblemDetailsOnLogin() throws Exception {
        var filter = new RateLimitFilter(props, Clock.systemUTC());
        MockHttpServletResponse last = null;
        for (int i = 0; i < 3; i++) {
            last = new MockHttpServletResponse();
            filter.doFilter(new MockHttpServletRequest("POST", "/api/auth/login"), last, new MockFilterChain());
        }
        assertThat(last.getStatus()).isEqualTo(429);
        assertThat(last.getContentType()).isEqualTo("application/problem+json");
        assertThat(last.getHeader("Retry-After")).isNotBlank();
    }

    @Test
    void ignoresReadsAndOtherEndpoints() throws Exception {
        var filter = new RateLimitFilter(props, Clock.systemUTC());
        for (int i = 0; i < 10; i++) {
            var res = new MockHttpServletResponse();
            filter.doFilter(new MockHttpServletRequest("GET", "/api/jobs"), res, new MockFilterChain());
            assertThat(res.getStatus()).isEqualTo(200);
        }
    }
}
