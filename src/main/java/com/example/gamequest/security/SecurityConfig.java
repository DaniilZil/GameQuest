package com.example.gamequest.security;

import com.example.gamequest.error.ApiError;
import com.example.gamequest.repository.AppUserRepository;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JwtTokens tokens, AppUserRepository users,
                                    ObjectMapper json, @Value("${app.cors-origins}") List<String> origins) {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Location"));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);

        AuthenticationEntryPoint unauthorized = (req, res, ex) ->
                writeError(json, req, res, HttpStatus.UNAUTHORIZED, "authentication required");
        return http.csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(source))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler((req, res, ex) ->
                                writeError(json, req, res, HttpStatus.FORBIDDEN, "admin access required")))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/quests").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/quests/{id}").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/quests/{id}").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/quests/{id}/attempts").authenticated()
                        .requestMatchers("/api/attempts/mine", "/api/attempts/{id}").authenticated()
                        .anyRequest().permitAll())
                .addFilterBefore(new JwtFilter(tokens, users, unauthorized), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private static void writeError(ObjectMapper json, HttpServletRequest req, HttpServletResponse res,
                                   HttpStatus status, String message) throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(res.getOutputStream(), ApiError.of(status, message, req.getRequestURI()));
    }
}
