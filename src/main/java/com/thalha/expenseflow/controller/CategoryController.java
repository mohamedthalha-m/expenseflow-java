package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.entity.Category;
import com.thalha.expenseflow.repository.CategoryRepository;
import com.thalha.expenseflow.util.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository repository;

    public CategoryController(CategoryRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Map<String, Object>> getAll(HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Category c : repository.findByPresetTrueOrUserId(userId)) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("name", c.getName());
            item.put("is_preset", c.isPreset());
            item.put("user_id", c.getUserId());
            result.add(item);
        }
        return result;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> add(@RequestBody Map<String, String> body,
                                                   HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        String name = body.get("name");
        if (name == null || name.isBlank()) {
            return ResponseEntity.status(400).body(Map.of("message", "Category name is required"));
        }
        String trimmed = name.trim();
        for (Category c : repository.findByPresetTrueOrUserId(userId)) {
            if (c.getName().equalsIgnoreCase(trimmed)) {
                return ResponseEntity.status(400).body(Map.of("message", "Category already exists"));
            }
        }
        Category category = new Category();
        category.setName(trimmed);
        category.setPreset(false);
        category.setUserId(userId);
        repository.save(category);
        return ResponseEntity.status(201).body(Map.of("message", "Category added"));
    }
}