package com.planoacao.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.planoacao.dto.ApiErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Deque;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final Set<String> ROTAS_LIMITADAS = Set.of(
            "/api/v1/auth/login",
            "/api/v1/auth/register"
    );

    private final ObjectMapper objectMapper;
    private final int maxRequestsPerMinute;
    private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    public RateLimitFilter(
            ObjectMapper objectMapper,
            @Value("${app.rate-limit.auth-requests-per-minute:15}") int maxRequestsPerMinute
    ) {
        this.objectMapper = objectMapper;
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (!"POST".equalsIgnoreCase(request.getMethod()) || !ROTAS_LIMITADAS.contains(uri)) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = request.getRemoteAddr() + ":" + uri;
        long agora = Instant.now().toEpochMilli();
        Deque<Long> timestamps = buckets.computeIfAbsent(clientKey, k -> new ConcurrentLinkedDeque<>());

        boolean permitido;
        long retryAfterSeconds = 60;
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && agora - timestamps.peekFirst() >= WINDOW_MS) {
                timestamps.pollFirst();
            }
            if (timestamps.size() < maxRequestsPerMinute) {
                timestamps.addLast(agora);
                permitido = true;
            } else {
                permitido = false;
                long maisAntigo = timestamps.peekFirst() != null ? timestamps.peekFirst() : agora;
                retryAfterSeconds = Math.max(1, (WINDOW_MS - (agora - maisAntigo) + 999) / 1000);
            }
        }

        if (!permitido) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            ApiErrorResponse body = ApiErrorResponse.of(
                    HttpStatus.TOO_MANY_REQUESTS.value(),
                    "Too Many Requests",
                    "Muitas tentativas em sequência. Aguarde " + retryAfterSeconds + " segundos e tente novamente.",
                    uri
            );
            objectMapper.writeValue(response.getWriter(), body);
            return;
        }

        filterChain.doFilter(request, response);
    }

    public void limparBuckets() {
        buckets.clear();
    }
}
