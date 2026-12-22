package com.thalha.expenseflow.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thalha.expenseflow.entity.Category;
import com.thalha.expenseflow.entity.Expense;
import com.thalha.expenseflow.entity.User;
import com.thalha.expenseflow.repository.ExpenseRepository;
import com.thalha.expenseflow.util.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    public record ExpenseRequest(
            BigDecimal amount,
            @JsonProperty("category_id") Integer categoryId,
            @JsonProperty("expense_date") LocalDate expenseDate,
            @JsonProperty("payment_mode") String paymentMode,
            String notes) {
    }

    private final ExpenseRepository repository;

    public ExpenseController(ExpenseRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Map<String, Object>> getAll(HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        List<Expense> expenses = new ArrayList<>(repository.findByUserId(userId));
        expenses.sort(Comparator.comparing(Expense::getExpenseDate)
                .thenComparing(Expense::getId).reversed());

        List<Map<String, Object>> result = new ArrayList<>();
        for (Expense e : expenses) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", e.getId());
            item.put("user_id", userId);
            item.put("category_id", e.getCategory().getId());
            item.put("amount", e.getAmount());
            item.put("expense_date", e.getExpenseDate().toString());
            item.put("payment_mode", e.getPaymentMode());
            item.put("notes", e.getNotes() == null ? "" : e.getNotes());
            item.put("category_name", e.getCategory().getName());
            result.add(item);
        }
        return result;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> add(@RequestBody ExpenseRequest req,
                                                   HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        if (req.amount() == null || req.categoryId() == null
                || req.expenseDate() == null || req.paymentMode() == null) {
            return ResponseEntity.status(400).body(Map.of("message", "Missing required fields"));
        }
        Expense expense = new Expense();
        fill(expense, req, userId);
        repository.save(expense);
        return ResponseEntity.status(201).body(Map.of("message", "Expense added"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, String>> update(@PathVariable Integer id,
                                                      @RequestBody ExpenseRequest req,
                                                      HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        if (!repository.existsByIdAndUserId(id, userId)) {
            return ResponseEntity.status(404).body(Map.of("message", "Expense not found"));
        }
        Expense expense = new Expense();
        expense.setId(id);
        fill(expense, req, userId);
        repository.save(expense);
        return ResponseEntity.ok(Map.of("message", "Expense updated"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Integer id,
                                                      HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        if (!repository.existsByIdAndUserId(id, userId)) {
            return ResponseEntity.status(404).body(Map.of("message", "Expense not found"));
        }
        repository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Expense deleted"));
    }

    private void fill(Expense expense, ExpenseRequest req, Integer userId) {
        Category category = new Category();
        category.setId(req.categoryId());
        User user = new User();
        user.setId(userId);

        expense.setAmount(req.amount());
        expense.setExpenseDate(req.expenseDate());
        expense.setPaymentMode(req.paymentMode());
        expense.setNotes(req.notes() == null ? "" : req.notes());
        expense.setCategory(category);
        expense.setUser(user);
    }
}