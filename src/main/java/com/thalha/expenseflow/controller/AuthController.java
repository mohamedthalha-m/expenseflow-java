package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.entity.User;
import com.thalha.expenseflow.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository repository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthController(UserRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String email = body.get("email");
        String password = body.get("password");

        if (blank(username) || blank(email) || blank(password)) {
            return message(400, "All fields are required");
        }
        if (repository.existsByEmail(email) || repository.existsByUsername(username)) {
            return message(400, "Username or email already exists");
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(encoder.encode(password));
        repository.save(user);
        return message(201, "User registered successfully");
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body,
                                                     HttpSession session) {
        String email = body.get("email");
        String password = body.get("password");

        if (blank(email) || blank(password)) {
            return ResponseEntity.status(400).body(Map.of("message", "All fields are required"));
        }
        User user = repository.findByEmail(email);
        if (user == null || !encoder.matches(password, user.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("message", "Invalid credentials"));
        }
        session.setAttribute("userId", user.getId());
        session.setAttribute("username", user.getUsername());

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("email", user.getEmail());

        Map<String, Object> result = new HashMap<>();
        result.put("message", "Logged in successfully");
        result.put("user", userInfo);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpSession session) {
        session.invalidate();
        return Map.of("message", "Logged out successfully");
    }

    @GetMapping("/check")
    public Map<String, Object> check(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Map<String, Object> result = new HashMap<>();
        if (userId == null) {
            result.put("isAuthenticated", false);
            return result;
        }
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", userId);
        userInfo.put("username", session.getAttribute("username"));
        result.put("isAuthenticated", true);
        result.put("user", userInfo);
        return result;
    }

    private boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private ResponseEntity<Map<String, String>> message(int status, String text) {
        return ResponseEntity.status(status).body(Map.of("message", text));
    }
}