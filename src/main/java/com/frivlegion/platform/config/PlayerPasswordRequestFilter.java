package com.frivlegion.platform.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.IOException;

/**
 * Caches the JSON body of {@code PATCH /players/**} so {@code PlayerEventHandler} can read the
 * write-only {@code password} field that Spring Data REST drops when merging a PATCH (#72).
 * Spring Data REST only merges fields backed by a persistent property, and the password is
 * {@code @Transient}; without the raw body the new password would be silently ignored.
 */
@Component
public class PlayerPasswordRequestFilter extends OncePerRequestFilter {

    private static final int BODY_CACHE_LIMIT = 64 * 1024;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI();
        boolean isPlayerPatch = "PATCH".equalsIgnoreCase(request.getMethod())
            && uri != null
            && uri.startsWith("/players");

        if (isPlayerPatch && !(request instanceof ContentCachingRequestWrapper)) {
            filterChain.doFilter(new ContentCachingRequestWrapper(request, BODY_CACHE_LIMIT), response);
        } else {
            filterChain.doFilter(request, response);
        }
    }
}
