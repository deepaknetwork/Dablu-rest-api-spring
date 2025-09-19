package com.dablu.controller;

import com.dablu.dto.UserLoginDetail;
import com.dablu.dto.UserSignUpDetails;
import com.dablu.model.User;
import com.dablu.repository.UserRepository;
import com.dablu.service.EmailService;
import com.dablu.service.JwtTokenProvider;
import com.dablu.service.UserService;
import com.dablu.dto.Email;

import java.util.Optional;
import java.util.Map;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtTokenProvider tokenProvider;

    @Autowired
    UserRepository userRepository;

    @Autowired
    UserService userService;

    @Autowired
    EmailService emailService;

    @Value("${app.production}")
    private boolean isProduction;

    @PostMapping("/signup/email")
    public ResponseEntity<?> signUpWithEmail(@RequestBody Email req) {
        Optional<User> existingUser = userRepository.findByEmail(req.email());
        if (existingUser.isPresent()) {
            throw new RuntimeException("User already exists with email: " + req.email());
        }

        String otp = userService.generateOTP();  
        userService.saveOtpForEmail(req.email(), otp);  
        emailService.sendOtpEmail(req.email(), otp);  

        return ResponseEntity.ok(Map.of("message", "OTP sent to email"));
    }

    @PostMapping("/signup/verify-otp")
    public ResponseEntity<?> verifyOtpAndCreateUser(@RequestBody UserSignUpDetails user, HttpServletResponse response) {

        boolean validOtp = userService.verifyOtp(user.email(), user.otp());
        if (!validOtp) {
            throw new RuntimeException("Invalid OTP");
        }
        User newUser = new User(user.name(), user.email(), user.password());
        userService.createUser(newUser);  // ID is generated here
        
        Long userId = newUser.getId();  // get the generated ID
        String jwtToken = tokenProvider.generateToken(userId); // generate token with user ID
        
        // Set JWT in cookie
        Cookie jwtCookie = new Cookie("jwt", jwtToken);
        jwtCookie.setHttpOnly(true);
        jwtCookie.setSecure(isProduction);
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge(24 * 60 * 60); // 1 day
        response.addCookie(jwtCookie);

        return ResponseEntity.ok(Map.of("message", "Signup successful"));
    }

    @PostMapping("/login/email")
    public ResponseEntity<?> loginWithEmail(@RequestBody UserLoginDetail user, HttpServletResponse response) {

        Optional<User> existingUser = userRepository.findByEmail(user.email());
        if (!existingUser.isPresent()) {
            throw new RuntimeException("User not exists with email: " + user.email());
        }

        if (existingUser.get().getPassword() == null || !existingUser.get().getPassword().equals(user.password())) {
            throw new RuntimeException("Invalid credentials");
        }

        String jwtToken = tokenProvider.generateToken(existingUser.get().getId()); // generate token with user ID

        // Set JWT in cookie
        Cookie jwtCookie = new Cookie("jwt", jwtToken);
        jwtCookie.setHttpOnly(true);
        jwtCookie.setSecure(isProduction);
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge(24 * 60 * 60); // 1 day
        response.addCookie(jwtCookie);

        return ResponseEntity.ok(Map.of("message", "Login successful"));
    }
}
