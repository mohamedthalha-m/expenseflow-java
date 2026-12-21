package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.entity.Budget;
import com.thalha.expenseflow.entity.User;
import com.thalha.expenseflow.repository.BudgetRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import com.thalha.expenseflow.repository.ExpenseRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Map;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetRepository repository;
    private final ExpenseRepository expenseRepository;

    public BudgetController(BudgetRepository repository, ExpenseRepository expenseRepository) {
        this.repository = repository;
        this.expenseRepository = expenseRepository;
    }

    @GetMapping("/status")
    public List<Map<String, Object>> status(HttpSession session) {
        Integer userId = currentUserId(session);
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(1).minusDays(1);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Budget b : repository.findByUserId(userId)) {
            BigDecimal spent = expenseRepository.totalSpent(userId, b.getCategory().getId(), start, end);
            result.add(Map.of(
                    "category", b.getCategory().getName(),
                    "limit", b.getMonthlyLimit(),
                    "spent", spent,
                    "remaining", b.getMonthlyLimit().subtract(spent)));
        }
        return result;
    }

    @GetMapping
    public List<Budget> getAll(HttpSession session) {
        return repository.findByUserId(currentUserId(session));
    }

    @PostMapping
    public Budget save(@RequestBody Budget budget, HttpSession session) {
        Integer userId = currentUserId(session);
        Budget old = repository.findByUserIdAndCategoryId(userId, budget.getCategory().getId());

        budget.setId(old == null ? null : old.getId());   // update or create
        User user = new User();
        user.setId(userId);
        budget.setUser(user);
        return repository.save(budget);
    }

    private Integer currentUserId(HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return userId;
    }
}