package com.java.settlecart.security;

import com.java.settlecart.entity.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.slf4j.MDC;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    public static final String MDC_USER_CODE = "userCode";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwtService.parseAndValidate(token);
                String tokenType = claims.get(JwtService.CLAIM_TYPE, String.class);

                if (JwtService.TYPE_ACCESS.equals(tokenType)) {
                    String userCode = jwtService.extractUserCode(claims);
                    if (userCode != null && !userCode.isBlank()) {
                        MDC.put(MDC_USER_CODE, userCode);
                    }
                    UUID userId = jwtService.extractUserId(claims);
                    Role role = jwtService.extractRole(claims);

                    var authority = new SimpleGrantedAuthority("ROLE_" + role.name());
                    var authentication = new UsernamePasswordAuthenticationToken(
                            userId, null, List.of(authority));
                    authentication.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    log.trace("Authenticated request for userCode={} userId={} role={}", userCode, userId, role);
                } else {
                    log.warn("Rejected non-access token (type={}) on {}", tokenType, request.getRequestURI());
                }
            } catch (JwtException | IllegalArgumentException ex) {
                log.warn("Invalid JWT on {}: {}", request.getRequestURI(), ex.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }
}