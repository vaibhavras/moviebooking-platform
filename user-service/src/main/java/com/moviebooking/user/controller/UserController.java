package com.moviebooking.user.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
@Slf4j
public class UserController {
    
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@RequestBody Map<String, Object> request) {
        log.info("User registration request received");
        // TODO: Implement user registration logic
        return ResponseEntity.ok(Map.of("message", "User registration endpoint - to be implemented"));
    }
    
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Map<String, Object> request) {
        log.info("User login request received");
        // TODO: Implement user login and JWT token generation
        return ResponseEntity.ok(Map.of("message", "User login endpoint - to be implemented", 
                                        "token", "sample-jwt-token"));
    }
}
