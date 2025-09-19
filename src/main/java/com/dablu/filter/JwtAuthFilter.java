package com.dablu.filter;

import java.io.IOException;
import java.util.List;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.dablu.model.User;
import com.dablu.repository.UserRepository;
import com.dablu.service.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        if (path.startsWith("/auth/") || path.equals("/health") || path.startsWith("/login")) {
            chain.doFilter(request, response);
            System.out.println("Skipping JWT filter for public endpoint: " + path);
            return;
        }

        // Extract token from cookie 
        String token = null;
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("jwt".equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }
        System.out.println("Extracted token: " + token);

        if (token == null) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden: No token provided");
            return;
        }

        try {
            long id = tokenProvider.getUserIdFromToken(token);
            User user = userRepository.findById(id).orElse(null);
            if (user == null) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden: Invalid user");
                return;
            }

            // Suppose userId is a Long
UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
    id, // principal → use ID instead of email
    null,   // credentials (can be null for JWT)
    List.of(new SimpleGrantedAuthority("ROLE_USER")) // authorities
);

SecurityContextHolder.getContext().setAuthentication(auth);


        } catch (Exception ex) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden: Invalid token");
            return;
        }

        chain.doFilter(request, response);
    }
}
