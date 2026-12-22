package com.ibrahimahmads.github.vbooth.security.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private record Rule(String name, Set<String> methods, String pathPrefix,
                        int capacity, Duration period) {
        boolean matches(HttpServletRequest req) {
            return (methods.isEmpty() || methods.contains(req.getMethod()))
                    && req.getServletPath().startsWith(pathPrefix);
        }
    }

    // Semua aturan yang cocok diperiksa. Urutkan dari yang paling ketat.
    private static final List<Rule> RULES = List.of(
            new Rule("auth-login",     Set.of("POST"),        "/api/v1/auth/login",     3, Duration.ofMinutes(1)),
            new Rule("auth-register",     Set.of("POST"),        "/api/v1/auth/register",     5, Duration.ofMinutes(1)),
            new Rule("auth-login-google",     Set.of("POST"),        "/api/v1/auth/google",     3, Duration.ofMinutes(1)),
            new Rule("greeting", Set.of("POST", "PUT"), "/api/v1/greetings",  20, Duration.ofMinutes(1)),
            new Rule("global",   Set.of(),              "/api/",            200, Duration.ofMinutes(1))
    );

    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofMinutes(10))
            .maximumSize(100_000)
            .build();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        // Jangan batasi webhook Midtrans (sesuaikan path-nya) dan preflight CORS
        return "OPTIONS".equals(request.getMethod())
                || path.startsWith("/api/v1/payment/midtrans/notification");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String ip = request.getRemoteAddr();

        for (Rule rule : RULES) {
            if (!rule.matches(request)) continue;

            Bucket bucket = buckets.get(rule.name() + ":" + ip, k -> newBucket(rule));
            ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

            if (!probe.isConsumed()) {
                long retryAfter = Math.max(1, Duration.ofNanos(probe.getNanosToWaitForRefill()).toSeconds());
                log.warn("Rate limit '{}' terlampaui dari IP {} di {}", rule.name(), ip, request.getServletPath());
                reject(response, retryAfter);
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private Bucket newBucket(Rule rule) {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(rule.capacity())
                        .refillIntervally(rule.capacity(), rule.period())
                        .build())
                .build();
    }

    private void reject(HttpServletResponse response, long retryAfterSeconds) throws IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("""
                {
                  "status": 429,
                  "code": "TOO_MANY_REQUESTS",
                  "message": "Terlalu banyak permintaan, coba lagi dalam %d detik",
                  "timestamp": "%s"
                }
                """.formatted(retryAfterSeconds, Instant.now()));
    }
}