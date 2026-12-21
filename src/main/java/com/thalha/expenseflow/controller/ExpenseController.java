package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.entity.Expense;
import com.thalha.expenseflow.repository.ExpenseRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.thalha.expenseflow.entity.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseRepository repository;

    public ExpenseController(ExpenseRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Expense> getAll(HttpSession session) {
        return repository.findByUserId(currentUserId(session));
    }

    @PostMapping
    public Expense add(@RequestBody Expense expense, HttpSession session) {
        User user = new User();
        user.setId(currentUserId(session));
        expense.setId(null);        // always a new record
        expense.setUser(user);
        return repository.save(expense);
    }

    private Integer currentUserId(HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return userId;
    }

    @PutMapping("/{id}")
    public Expense update(@PathVariable Integer id, @RequestBody Expense expense, HttpSession session) {
        Integer userId = currentUserId(session);
        checkOwner(id, userId);

        User user = new User();
        user.setId(userId);
        expense.setId(id);
        expense.setUser(user);       // keep the owner
        return repository.save(expense);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Integer id, HttpSession session) {
        checkOwner(id, currentUserId(session));
        repository.deleteById(id);
    }

    private void checkOwner(Integer id, Integer userId) {
        if (!repository.existsByIdAndUserId(id, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}