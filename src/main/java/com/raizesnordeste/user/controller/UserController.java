package com.raizesnordeste.user.controller;

import com.raizesnordeste.user.dto.UserCreateRequest;
import com.raizesnordeste.user.dto.UserResponse;
import com.raizesnordeste.user.dto.UserUpdateRequest;
import com.raizesnordeste.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(
            @Valid @RequestBody UserCreateRequest request,
            @RequestHeader(value = "X-Actor-User-Id", required = false) Long actorUserId
    ) {
        UserResponse created = userService.create(request, actorUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> findAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> findById(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.findById(userId));
    }

    @PutMapping("/{userId}")
    public ResponseEntity<UserResponse> update(
            @PathVariable Long userId,
            @Valid @RequestBody UserUpdateRequest request,
            @RequestHeader(value = "X-Actor-User-Id", required = false) Long actorUserId
    ) {
        return ResponseEntity.ok(userService.update(userId, request, actorUserId));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> delete(@PathVariable Long userId) {
        userService.delete(userId);
        return ResponseEntity.noContent().build();
    }
}