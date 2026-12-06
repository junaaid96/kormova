package dev.kormova.common;

import dev.kormova.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-window rate limiting per client IP for the endpoints worth protecting: sign-in/registration
 * (credential stuffing) and AI calls (expensive). Answers 429 with Problem Details and Retry-After.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final AppProperties props;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public RateLimitFilter(AppProperties props) {
        this(props, Clock.systemUTC());
    }

    RateLimitFilter(AppProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
    }

    private static final class Window {
        long minute;
        int count;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return bucket(request) == null;
    }

    private String bucket(HttpServletRequest request) {
        var uri = request.getRequestURI();
        if (!"POST".equals(request.getMethod())) return null;
        if (uri.equals("/api/auth/login") || uri.equals("/api/auth/register")) return "auth";
        if (uri.startsWith("/api/ai/")) return "ai";
        return null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var bucket = bucket(request);
        var limit = "auth".equals(bucket) ? props.rateLimit().authPerMinute() : props.rateLimit().aiPerMinute();
        if (limit <= 0 || tryAcquire(bucket + ":" + request.getRemoteAddr(), limit)) {
            chain.doFilter(request, response);
            return;
        }
        var nowSec = clock.millis() / 1000;
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", String.valueOf(60 - nowSec % 60));
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write("{\"type\":\"https://kormova.dev/problems/too-many-requests\",\"title\":\"Too many requests\","
                + "\"status\":429,\"detail\":\"Slow down a little and try again in a minute.\"}");
    }

    boolean tryAcquire(String key, int limit) {
        var minute = clock.millis() / 60_000;
        var window = windows.computeIfAbsent(key, k -> new Window());
        synchronized (window) {
            if (window.minute != minute) {
                window.minute = minute;
                window.count = 0;
            }
            if (window.count >= limit) return false;
            window.count++;
            return true;
        }
    }
}
