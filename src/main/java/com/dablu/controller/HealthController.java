package com.dablu.controller;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RestController

// @RequestMapping("/api")
public class HealthController {
    @GetMapping("/health")
    public String healthCheck() {
        return "OK";
    }
    @GetMapping("/hello")
    public String helloWorld() {
        Long userId = (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        return "Hello World! + User ID: " + userId;
    }
}
