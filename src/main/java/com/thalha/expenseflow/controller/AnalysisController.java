package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.repository.ExpenseRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final ExpenseRepository expenseRepository;

    public AnalysisController(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @GetMapping("/by-category")
    public List<Map<String, Object>> byCategory(HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(1).minusDays(1);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : expenseRepository.totalsByCategory(userId, start, end)) {
            result.add(Map.of("category", row[0], "total", row[1]));
        }
        return result;
    }
}