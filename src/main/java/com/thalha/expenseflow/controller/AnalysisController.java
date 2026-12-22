package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.repository.ExpenseRepository;
import com.thalha.expenseflow.util.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final ExpenseRepository expenseRepository;

    public AnalysisController(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary(HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(1).minusDays(1);
        LocalDate prevStart = start.minusMonths(1);
        LocalDate prevEnd = start.minusDays(1);

        BigDecimal current = expenseRepository.totalBetween(userId, start, end);
        BigDecimal previous = expenseRepository.totalBetween(userId, prevStart, prevEnd);

        List<Map<String, Object>> categoryTotals = new ArrayList<>();
        Map<String, Object> highest = null;
        for (Object[] row : expenseRepository.totalsByCategory(userId, start, end)) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", row[0]);
            item.put("total", row[1]);
            categoryTotals.add(item);
            if (highest == null
                    || ((BigDecimal) row[1]).compareTo((BigDecimal) highest.get("total")) > 0) {
                highest = item;
            }
        }

        String insight;
        if (previous.compareTo(BigDecimal.ZERO) > 0) {
            double diff = current.subtract(previous)
                    .divide(previous, 4, RoundingMode.HALF_UP).doubleValue() * 100;
            insight = String.format(Locale.ROOT, "You spent %.1f%% %s than last month.",
                    Math.abs(diff), diff > 0 ? "more" : "less");
        } else {
            insight = "Keep tracking to see monthly comparisons!";
        }

        Map<String, Object> result = new HashMap<>();
        result.put("currentTotal", current);
        result.put("prevTotal", previous);
        result.put("categoryTotals", categoryTotals);
        result.put("highestCategory", highest);
        result.put("insight", insight);
        return result;
    }

    @GetMapping("/trends")
    public List<Map<String, Object>> trends(HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : expenseRepository.monthlyTotals(userId)) {
            result.add(Map.of("year", row[0], "month", row[1], "total", row[2]));
        }
        return result;
    }

    @GetMapping("/predict")
    public Map<String, Object> predict(HttpSession session) {
        Integer userId = SessionUtil.userId(session);

        List<Map<String, Object>> historical = new ArrayList<>();
        for (Object[] row : expenseRepository.monthlyTotals(userId)) {
            historical.add(Map.of("year", row[0], "month", row[1], "total", row[2]));
        }

        Map<String, Object> result = new HashMap<>();
        if (historical.isEmpty()) {
            result.put("nextMonthPrediction", 0);
            result.put("confidence", 0);
            result.put("insight", "Add some expenses to see predictions.");
            result.put("forecast", List.of());
            result.put("range", Map.of("min", 0, "max", 0));
            result.put("model_used", "none");
            return result;
        }

        Map<String, Object> ml;
        try {
            ml = RestClient.create()
                    .post()
                    .uri("http://localhost:5001/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("historical", historical))
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Forecasting error");
        }

        result.put("nextMonthPrediction", ml.get("prediction"));
        result.put("confidence", ml.get("confidence"));
        result.put("insight", ml.get("insight"));
        result.put("forecast", ml.get("forecast"));
        result.put("range", ml.get("range"));
        result.put("model_used", ml.get("model_used"));
        return result;
    }
}