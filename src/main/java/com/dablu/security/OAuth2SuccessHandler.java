package com.dablu.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.dablu.service.JwtTokenProvider;
import com.dablu.model.User;
import com.dablu.repository.UserRepository;
import com.dablu.service.UserService;
import jakarta.servlet.http.Cookie;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserService userService;
    private final UserRepository userRepository;

    @Value("${app.production}")
    private boolean isProduction;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {

        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        String email = oauthToken.getPrincipal().getAttribute("email");
        String name = oauthToken.getPrincipal().getAttribute("name");
        String avatar = oauthToken.getPrincipal().getAttribute("picture");

        Optional<User> optionalUser = userRepository.findByEmail(email);
        User user;
        if (optionalUser.isEmpty()) {
            user = new User(name, email);
            user.setAvatar(avatar);
            userService.createUser(user);
        } else {
            user = optionalUser.get();
        }

        String jwtToken = jwtTokenProvider.generateToken(email);

        jakarta.servlet.http.Cookie jwtCookie = new jakarta.servlet.http.Cookie("jwt", jwtToken);
        jwtCookie.setHttpOnly(true);
        jwtCookie.setSecure(isProduction); // ✅ Secure only in production
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge(24 * 60 * 60 * 7); // 1 day
        response.addCookie(jwtCookie);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\": \"Login successful\"}");
    }
}

