package com.thalha.expenseflow.repository;

import com.thalha.expenseflow.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface ExpenseRepository extends JpaRepository<Expense, Integer> {
    List<Expense> findByUserId(Integer userId);

    boolean existsByIdAndUserId(Integer id, Integer userId);

    @Query("select coalesce(sum(e.amount), 0) from Expense e " +
            "where e.user.id = :userId and e.category.id = :categoryId " +
            "and e.expenseDate between :start and :end")
    BigDecimal totalSpent(@Param("userId") Integer userId,
                          @Param("categoryId") Integer categoryId,
                          @Param("start") LocalDate start,
                          @Param("end") LocalDate end);

    @Query("select e.category.name, sum(e.amount) from Expense e " +
            "where e.user.id = :userId and e.expenseDate between :start and :end " +
            "group by e.category.name")
    List<Object[]> totalsByCategory(@Param("userId") Integer userId,
                                    @Param("start") LocalDate start,
                                    @Param("end") LocalDate end);

    @Query("select e from Expense e where e.user.id in :userIds order by e.expenseDate desc")
    List<Expense> findByUserIds(@Param("userIds") List<Integer> userIds);

    @Query("select year(e.expenseDate), month(e.expenseDate), sum(e.amount) from Expense e " +
            "where e.user.id = :userId " +
            "group by year(e.expenseDate), month(e.expenseDate) " +
            "order by year(e.expenseDate), month(e.expenseDate)")
    List<Object[]> monthlyTotals(@Param("userId") Integer userId);

    @Query("select coalesce(sum(e.amount), 0) from Expense e " +
            "where e.user.id = :userId and e.expenseDate between :start and :end")
    BigDecimal totalBetween(@Param("userId") Integer userId,
                            @Param("start") LocalDate start,
                            @Param("end") LocalDate end);
}