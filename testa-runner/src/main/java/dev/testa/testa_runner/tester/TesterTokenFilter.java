package dev.testa.testa_runner.tester;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class TesterTokenFilter extends OncePerRequestFilter {

    private final byte[] expected;

    public TesterTokenFilter(
            @Value("${tester.api-token}") String key) {

        if (key == null || key.isBlank()) {

            throw new IllegalArgumentException(
                "TESTER_API_TOKEN must be set"
            );
        }

        expected = ("Bearer " + key)
                .getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String auth = request.getHeader("Authorization");

        if (auth == null
                || !MessageDigest.isEqual(
                    expected,
                    auth.getBytes(StandardCharsets.UTF_8)
                )) {

            response.setStatus(
                HttpServletResponse.SC_UNAUTHORIZED
            );

            response.setHeader(
                "WWW-Authenticate",
                "Bearer"
            );

            response.setContentType("application/json");

            response.getWriter().write(
                "{\"error\":\"Unauthorized\"}"
            );

            return;
        }

        filterChain.doFilter(request, response);
    }
}