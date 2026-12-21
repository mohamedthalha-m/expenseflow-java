package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.entity.Category;
import com.thalha.expenseflow.repository.CategoryRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository repository;

    public CategoryController(CategoryRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Category> getAll() {
        return repository.findAll();
    }

    @PostMapping
    public Category add(@RequestBody Category category) {
        return repository.save(category);
    }
}