package com.thalha.expenseflow.repository;

import com.thalha.expenseflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Integer> {
    boolean existsByEmail(String email);   // Spring writes the query for you
    User findByEmail(String email);
    boolean existsByUsername(String username);
}