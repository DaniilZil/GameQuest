package com.example.gamequest.security;

import com.example.gamequest.dto.AuthDtos.Account;
import com.example.gamequest.repository.AppUserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

class JwtFilter extends OncePerRequestFilter {
    private final JwtTokens tokens;
    private final AppUserRepository users;
    private final AuthenticationEntryPoint unauthorized;

    JwtFilter(JwtTokens tokens, AppUserRepository users, AuthenticationEntryPoint unauthorized) {
        this.tokens = tokens;
        this.users = users;
        this.unauthorized = unauthorized;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            try {
                var user = users.findById(tokens.userId(header.substring(7)))
                        .orElseThrow(() -> new BadCredentialsException("unknown account"));
                var role = new SimpleGrantedAuthority("ROLE_" + user.getRole());
                var auth = UsernamePasswordAuthenticationToken.authenticated(Account.from(user), null, List.of(role));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (JwtException | IllegalArgumentException | BadCredentialsException invalid) {
                unauthorized.commence(request, response, new BadCredentialsException("invalid token", invalid));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
