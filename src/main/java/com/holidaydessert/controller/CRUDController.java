package com.holidaydessert.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.holidaydessert.model.Member;
import com.holidaydessert.repository.MemberRepository;

/** 會員增刪改查範例，只在開發環境啟用；正式環境（prod）不會載入，避免一般會員改到別人的資料 */
@RestController
@Profile("!prod")
@RequestMapping("/api/member")
@Tag(name = "Member Management")
public class CRUDController {

    @Autowired
    private MemberRepository memberRepository;

    // GET 所有用戶或根據姓名和郵箱過濾用戶
    @GetMapping
    @Operation(summary = "Get all users or filter by name and email")
    public ResponseEntity<List<Member>> getAllUsers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email) {
        try {
            List<Member> users;
            if (name != null && email != null) {
                users = memberRepository.findByMemNameAndMemEmail(name, email);
            } else if (name != null) {
                users = memberRepository.findByMemName(name);
            } else if (email != null) {
                users = memberRepository.findByMemEmailContaining(email);
            } else {
                users = memberRepository.findAll();
            }
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    // POST 創建新用戶
    @PostMapping
    @Operation(summary = "Create a new user with name and email")
    public ResponseEntity<Member> createUser(@RequestBody Member user) {
        try {
        	Member savedUser = memberRepository.save(user);
            return ResponseEntity.status(201).body(savedUser);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    // GET 根據ID獲取用戶
    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<Member> getUserById(@PathVariable Integer id) {
        return memberRepository.findById(id)
                .map(user -> ResponseEntity.ok().body(user))
                .orElse(ResponseEntity.notFound().build());
    }

    // PUT 更新用戶
    @PutMapping("/{id}")
    @Operation(summary = "Update user by ID")
    public ResponseEntity<Member> updateUser(@PathVariable Integer id, @RequestBody Member userDetails) {
        return memberRepository.findById(id)
                .map(user -> {
                    user.setMemName(userDetails.getMemName());
                    user.setMemEmail(userDetails.getMemEmail());
                    Member updatedUser = memberRepository.save(user);
                    return ResponseEntity.ok().body(updatedUser);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE 刪除用戶
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete user by ID")
    public ResponseEntity<?> deleteUser(@PathVariable Integer id) {
        return memberRepository.findById(id)
                .map(user -> {
                	memberRepository.delete(user);
                    return ResponseEntity.ok().build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
