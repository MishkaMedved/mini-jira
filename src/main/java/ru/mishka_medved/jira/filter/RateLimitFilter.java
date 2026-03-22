package ru.mishka_medved.jira.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiting: не более {@code capacity} запросов за {@code refillSeconds} секунд на IP.
 * Бакеты хранятся in-memory (ConcurrentHashMap) — достаточно для локального использования.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String HEADER_REMAINING = "X-Rate-Limit-Remaining";
    private static final String HEADER_RETRY     = "X-Rate-Limit-Retry-After-Seconds";

    @Value("${app.rate-limit.capacity}")
    private long capacity;

    @Value("${app.rate-limit.refill-tokens}")
    private long refillTokens;

    @Value("${app.rate-limit.refill-seconds}")
    private long refillSeconds;

    // IP → Bucket
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String ip     = resolveClientIp(request);
        Bucket bucket = buckets.computeIfAbsent(ip, k -> newBucket());

        long available = bucket.getAvailableTokens();
        response.setHeader(HEADER_REMAINING, String.valueOf(available));

        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
        } else {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader(HEADER_RETRY, String.valueOf(refillSeconds));
            response.getWriter().write("{\"status\":429,\"message\":\"Too many requests\"}");
        }
    }

    private Bucket newBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(capacity)
                .refillGreedy(refillTokens, Duration.ofSeconds(refillSeconds))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    /** Учитываем X-Forwarded-For для случаев с прокси. */
    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
