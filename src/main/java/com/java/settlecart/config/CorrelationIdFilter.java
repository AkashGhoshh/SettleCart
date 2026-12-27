package com.java.settlecart.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.java.settlecart.security.JwtAuthFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Attaches a requestId to SLF4J MDC and logs requests smartly by outcome:
 * - 5xx / uncaught exception -> ERROR (with exception details)
 * - 4xx or slow (> 500 ms) -> WARN
 * - Fast 2xx / 3xx -> DEBUG (quiet in prod)
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";
    private static final long SLOW_REQUEST_THRESHOLD_MS = 500;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals("/actuator/health")
                || path.startsWith("/actuator/health/")
                || path.equals("/actuator/info")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String requestId = resolveRequestId(request);
        long startNanos = System.nanoTime();
        Exception failure = null;

        MDC.put(MDC_KEY, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);

        try {
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            failure = ex;
            throw ex; // Never swallow — let Spring / GlobalExceptionHandler build the HTTP response
        } finally {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            int status = response.getStatus();
            String fullPath = request.getQueryString() != null
                    ? request.getRequestURI() + "?" + request.getQueryString()
                    : request.getRequestURI();
            logOutcome(request.getMethod(), fullPath, status, durationMs, failure);
            // Critical: Tomcat reuses threads, so leaving MDC dirty leaks requestId into
            // future requests
            MDC.remove(MDC_KEY); // clears requestId
            MDC.remove(JwtAuthFilter.MDC_USER_CODE); // clears userCode
        }
    }

    // picks ERROR (crash / 5xx), WARN (4xx / > 500 ms), or DEBUG (fast 2xx/3xx)
    private void logOutcome(String method, String uri, int status, long durationMs, Exception failure) {
        String statusText = formatStatus(status);
        if (failure != null) {
            log.error("HTTP {} {} -> FAILED ({} ms) | error={}",
                    method, uri, durationMs, failure.getMessage(), failure);
        } else if (status >= 500) {
            log.error("HTTP {} {} -> {} ({} ms)", method, uri, statusText, durationMs);
        } else if (status >= 400) {
            log.warn("HTTP {} {} -> {} ({} ms)", method, uri, statusText, durationMs);
        } else if (durationMs > SLOW_REQUEST_THRESHOLD_MS) {
            log.warn("SLOW HTTP {} {} -> {} ({} ms)", method, uri, statusText, durationMs);
        } else {
            log.debug("HTTP {} {} -> {} ({} ms)", method, uri, statusText, durationMs);
        }
    }

    // turns 200 into "200 OK", 403 into "403 Forbidden".
    private String formatStatus(int status) {
        HttpStatus resolved = HttpStatus.resolve(status);
        return resolved != null
                ? status + " " + resolved.getReasonPhrase()
                : String.valueOf(status);
    }

    // validates header or generates UUID.randomUUID()
    private String resolveRequestId(HttpServletRequest request) {
        String incoming = request.getHeader(REQUEST_ID_HEADER);
        if (incoming != null && !incoming.isBlank() && incoming.length() <= 64) {
            return incoming.trim();
        }
        return UUID.randomUUID().toString();
    }
}
