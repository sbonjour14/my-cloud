package com.github.sbonjour.my_cloud.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import com.github.sbonjour.my_cloud.entity.User;
import com.github.sbonjour.my_cloud.repository.UserRepository;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Authenticates requests using the JWT stored in the {@code my-cloud-token}
 * cookie.
 * Runs once per request, inside the Spring Security filter chain.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    private static final String INTERNAL_PATH_PATTERN = "/media/*/thumbnail-ready";

    /**
     * Extracts the JWT from the {@code my-cloud-token} cookie.
     *
     * @param request the incoming HTTP request
     * @return the token, or null if the request has no such cookie
     */
    private String extractTokenFromCookie(HttpServletRequest request) {

        if (request.getCookies() == null)
            return null;

        return Arrays.stream(request.getCookies())
                .filter(cookie -> cookie.getName().equals("my-cloud-token"))
                .findFirst()
                .map(Cookie::getValue)
                .orElse(null);
    }

    /**
     * Skips the internal endpoint {@code /media/{id}/thumbnail-ready}, which is
     * not called by users and therefore carries no JWT.
     *
     * @param request the incoming HTTP request
     * @return true if the request targets the internal endpoint
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return PATH_MATCHER.match(INTERNAL_PATH_PATTERN, request.getRequestURI());
    }

    /**
     * Authenticates the user from the JWT cookie.
     *
     * If the cookie is present and the token is valid, the user id is extracted
     * from the token, the matching user is loaded from the database, and the
     * authentication is set in the security context with the user's role.
     * If the cookie is missing, the token is invalid, or the user no longer
     * exists, the request continues unauthenticated and is rejected later by
     * the security rules.
     *
     * @param request     the incoming HTTP request
     * @param response    the HTTP response
     * @param filterChain the filter chain to pass control to the next filter
     * @throws ServletException if an error occurs during filtering
     * @throws IOException      if an I/O error occurs during filtering
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String token = extractTokenFromCookie(request);

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (jwtService.isTokenValid(token)) {
            UUID userId = jwtService.extractUserId(token);

            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                filterChain.doFilter(request, response);
                return;
            }

            var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));

            var authentication = new UsernamePasswordAuthenticationToken(
                    user, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}