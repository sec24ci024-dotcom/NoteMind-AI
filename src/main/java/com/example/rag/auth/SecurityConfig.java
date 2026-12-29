package com.example.rag.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.*;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import jakarta.servlet.http.*;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new Pbkdf2PasswordEncoder("", 16, 600000,
                Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, Accounts accounts) throws Exception {
        // Keep Spring's default CSRF and session fixation protection.
        http.authorizeHttpRequests(r -> r
            .requestMatchers("/login.html","/auth.css","/auth.js","/auth/csrf",
                    "/auth/register","/auth/reset","/error","/favicon.ico").permitAll()
            .requestMatchers("/api/search","/api/db-health","/api/embedding/test").denyAll()
            .anyRequest().authenticated())
            .requestCache(c -> c.disable())
            .exceptionHandling(c -> c.authenticationEntryPoint((req,res,ex) -> {
                if (req.getRequestURI().startsWith("/api/")) res.setStatus(401);
                else res.sendRedirect("/login.html");
            }))
            .formLogin(f -> f.loginPage("/login.html").loginProcessingUrl("/auth/login")
                .successHandler((req,res,a) -> res.setStatus(204))
                .failureHandler((req,res,e) -> res.setStatus(401)).permitAll())
            .logout(l -> l.logoutUrl("/auth/logout").invalidateHttpSession(true)
                .deleteCookies("JSESSIONID").logoutSuccessHandler((req,res,a) -> res.setStatus(204)))
            .addFilterBefore((request,response,chain) -> {
                var req = (HttpServletRequest) request;
                var auth = org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication();
                if (auth != null && auth.getPrincipal() instanceof UserDetails u && !accounts.current(u)) {
                    var session = req.getSession(false);
                    if (session != null) session.invalidate();
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                    var res = (HttpServletResponse) response;
                    if (req.getRequestURI().startsWith("/api/")) res.setStatus(401);
                    else res.sendRedirect("/login.html");
                    return;
                }
                chain.doFilter(request,response);
            }, AuthorizationFilter.class);
        return http.build();
    }
}
