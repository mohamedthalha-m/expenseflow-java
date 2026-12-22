package com.thalha.expenseflow.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thalha.expenseflow.entity.Budget;
import com.thalha.expenseflow.entity.Category;
import com.thalha.expenseflow.entity.User;
import com.thalha.expenseflow.repository.BudgetRepository;
import com.thalha.expenseflow.repository.ExpenseRepository;
import com.thalha.expenseflow.util.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    public record BudgetRequest(
            @JsonProperty("category_id") Integer categoryId,
            BigDecimal amount,
            Integer month,
            Integer year) {
    }

    private final BudgetRepository repository;
    private final ExpenseRepository expenseRepository;

    public BudgetController(BudgetRepository repository, ExpenseRepository expenseRepository) {
        this.repository = repository;
        this.expenseRepository = expenseRepository;
    }

    @GetMapping
    public List<Map<String, Object>> getAll(@RequestParam Integer month,
                                            @RequestParam Integer year,
                                            HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.plusMonths(1).minusDays(1);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Budget b : repository.findByUserIdAndMonthAndYear(userId, month, year)) {
            BigDecimal spent = expenseRepository.totalSpent(
                    userId, b.getCategory().getId(), start, end);

            Map<String, Object> item = new HashMap<>();
            item.put("id", b.getId());
            item.put("user_id", userId);
            item.put("category_id", b.getCategory().getId());
            item.put("amount", b.getAmount());
            item.put("month", b.getMonth());
            item.put("year", b.getYear());
            item.put("category_name", b.getCategory().getName());
            item.put("spent", spent);
            result.add(item);
        }
        return result;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> save(@RequestBody BudgetRequest req,
                                                    HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        if (req.categoryId() == null || req.amount() == null
                || req.month() == null || req.year() == null) {
            return ResponseEntity.status(400).body(Map.of("message", "Missing required fields"));
        }

        Budget budget = repository.findByUserIdAndCategoryIdAndMonthAndYear(
                userId, req.categoryId(), req.month(), req.year());
        if (budget == null) {
            budget = new Budget();
            Category category = new Category();
            category.setId(req.categoryId());
            User user = new User();
            user.setId(userId);
            budget.setCategory(category);
            budget.setUser(user);
            budget.setMonth(req.month());
            budget.setYear(req.year());
        }
        budget.setAmount(req.amount());     // new or existing: just set the amount
        repository.save(budget);
        return ResponseEntity.ok(Map.of("message", "Budget set successfully"));
    }
}