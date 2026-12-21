package com.thalha.expenseflow.repository;

import com.thalha.expenseflow.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BudgetRepository extends JpaRepository<Budget, Integer> {
    List<Budget> findByUserId(Integer userId);
    Budget findByUserIdAndCategoryId(Integer userId, Integer categoryId);
}