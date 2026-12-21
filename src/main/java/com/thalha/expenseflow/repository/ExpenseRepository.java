package com.thalha.expenseflow.repository;

import com.thalha.expenseflow.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Integer> {
    List<Expense> findByUserId(Integer userId);

    boolean existsByIdAndUserId(Integer id, Integer userId);
}