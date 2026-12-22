package com.thalha.expenseflow.repository;

import com.thalha.expenseflow.entity.FamilyMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FamilyMemberRepository extends JpaRepository<FamilyMember, Integer> {
    FamilyMember findByUserId(Integer userId);
    List<FamilyMember> findByFamilyId(Integer familyId);
}