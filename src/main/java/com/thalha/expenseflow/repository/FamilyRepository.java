package com.thalha.expenseflow.repository;

import com.thalha.expenseflow.entity.Family;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FamilyRepository extends JpaRepository<Family, Integer> {
    Family findByInviteCode(String inviteCode);
}