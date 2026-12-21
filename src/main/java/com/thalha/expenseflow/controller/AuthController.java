package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.entity.User;
import com.thalha.expenseflow.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository repository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthController(UserRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/register")
    public String register(@RequestBody User user) {
        if (repository.existsByEmail(user.getEmail())) {
            return "Email already exists";
        }
        user.setPassword(encoder.encode(user.getPassword()));  // hash it
        repository.save(user);
        return "Registered successfully";
    }

    @PostMapping("/login")
    public String login(@RequestBody User request, HttpSession session) {
        User user = repository.findByEmail(request.getEmail());

        if (user == null || !encoder.matches(request.getPassword(), user.getPassword())) {
            return "Invalid email or password";
        }
        session.setAttribute("userId", user.getId());   // remember this user
        return "Login successful";
    }

    @GetMapping("/me")
    public String me(HttpSession session) {
        Object userId = session.getAttribute("userId");
        return userId == null ? "Not logged in" : "Logged in as user " + userId;
    }
}