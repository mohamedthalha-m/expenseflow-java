package com.thalha.expenseflow.controller;

import com.thalha.expenseflow.entity.Expense;
import com.thalha.expenseflow.entity.Family;
import com.thalha.expenseflow.entity.FamilyMember;
import com.thalha.expenseflow.entity.User;
import com.thalha.expenseflow.repository.ExpenseRepository;
import com.thalha.expenseflow.repository.FamilyMemberRepository;
import com.thalha.expenseflow.repository.FamilyRepository;
import com.thalha.expenseflow.repository.UserRepository;
import com.thalha.expenseflow.util.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/family")
public class FamilyController {

    private final FamilyRepository familyRepository;
    private final FamilyMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;

    public FamilyController(FamilyRepository familyRepository,
                            FamilyMemberRepository memberRepository,
                            UserRepository userRepository,
                            ExpenseRepository expenseRepository) {
        this.familyRepository = familyRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.expenseRepository = expenseRepository;
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, String> body,
                                                      HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        String name = body.get("name");
        if (name == null || name.isBlank()) {
            return message(400, "Family name is required");
        }
        if (memberRepository.findByUserId(userId) != null) {
            return message(400, "You are already in a family");
        }
        Family family = new Family();
        family.setName(name.trim());
        family.setAdminId(userId);
        family.setInviteCode(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        familyRepository.save(family);
        addMember(family.getId(), userId, "Admin");

        Map<String, Object> result = new HashMap<>();
        result.put("message", "Family created successfully");
        result.put("familyId", family.getId());
        result.put("inviteCode", family.getInviteCode());
        return ResponseEntity.status(201).body(result);
    }

    @PostMapping("/join")
    public ResponseEntity<Map<String, Object>> join(@RequestBody Map<String, String> body,
                                                    HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        Family family = familyRepository.findByInviteCode(body.get("inviteCode"));
        if (family == null) {
            return message(404, "Invalid invite code");
        }
        if (memberRepository.findByUserId(userId) != null) {
            return message(400, "You are already a member of a family");
        }
        addMember(family.getId(), userId, "Member");

        Map<String, Object> result = new HashMap<>();
        result.put("message", "Joined family successfully");
        result.put("familyId", family.getId());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/details")
    public Map<String, Object> details(HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        Map<String, Object> result = new HashMap<>();

        FamilyMember me = memberRepository.findByUserId(userId);
        if (me == null) {
            result.put("inFamily", false);
            return result;
        }
        Family family = familyRepository.findById(me.getFamilyId()).orElseThrow();

        Map<String, Object> familyInfo = new HashMap<>();
        familyInfo.put("id", family.getId());
        familyInfo.put("name", family.getName());
        familyInfo.put("inviteCode", family.getInviteCode());
        familyInfo.put("myRole", me.getRole());

        List<Map<String, Object>> members = new ArrayList<>();
        for (FamilyMember m : memberRepository.findByFamilyId(family.getId())) {
            User u = userRepository.findById(m.getUserId()).orElseThrow();
            Map<String, Object> item = new HashMap<>();
            item.put("username", u.getUsername());
            item.put("email", u.getEmail());
            item.put("role", m.getRole());
            item.put("joined_at", m.getJoinedAt() == null ? null : m.getJoinedAt().toString());
            members.add(item);
        }
        result.put("inFamily", true);
        result.put("family", familyInfo);
        result.put("members", members);
        return result;
    }

    @GetMapping("/expenses")
    public ResponseEntity<?> familyExpenses(HttpSession session) {
        Integer userId = SessionUtil.userId(session);
        FamilyMember me = memberRepository.findByUserId(userId);
        if (me == null) {
            return message(403, "You are not in a family");
        }
        List<Integer> userIds = memberRepository.findByFamilyId(me.getFamilyId())
                .stream().map(FamilyMember::getUserId).toList();

        List<Map<String, Object>> result = new ArrayList<>();
        for (Expense e : expenseRepository.findByUserIds(userIds)) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", e.getId());
            item.put("user_id", e.getUser().getId());
            item.put("category_id", e.getCategory().getId());
            item.put("amount", e.getAmount());
            item.put("expense_date", e.getExpenseDate().toString());
            item.put("payment_mode", e.getPaymentMode());
            item.put("notes", e.getNotes() == null ? "" : e.getNotes());
            item.put("category_name", e.getCategory().getName());
            item.put("spent_by", e.getUser().getUsername());
            result.add(item);
        }
        return ResponseEntity.ok(result);
    }

    private void addMember(Integer familyId, Integer userId, String role) {
        FamilyMember member = new FamilyMember();
        member.setFamilyId(familyId);
        member.setUserId(userId);
        member.setRole(role);
        member.setJoinedAt(LocalDateTime.now());
        memberRepository.save(member);
    }

    private ResponseEntity<Map<String, Object>> message(int status, String text) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", text);
        return ResponseEntity.status(status).body(body);
    }
}