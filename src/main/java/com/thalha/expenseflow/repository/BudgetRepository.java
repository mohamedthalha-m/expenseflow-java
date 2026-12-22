package com.thalha.expenseflow.repository;

import com.thalha.expenseflow.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BudgetRepository extends JpaRepository<Budget, Integer> {

    List<Budget> findByUserIdAndMonthAndYear(Integer userId, Integer month, Integer year);

    Budget findByUserIdAndCategoryIdAndMonthAndYear(Integer userId, Integer categoryId,
                                                    Integer month, Integer year);
}