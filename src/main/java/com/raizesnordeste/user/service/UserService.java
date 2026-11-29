package com.raizesnordeste.user.service;

import com.raizesnordeste.user.dto.UserCreateRequest;
import com.raizesnordeste.user.dto.UserResponse;
import com.raizesnordeste.user.dto.UserUpdateRequest;
import com.raizesnordeste.user.model.User;
import com.raizesnordeste.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(UserCreateRequest request, Long actorUserId) {
        String normalizedEmail = request.emailAddress().trim().toLowerCase();
        if (userRepository.existsByEmailAddress(normalizedEmail)) {
            throw new IllegalArgumentException("O endereço de e-mail já está em uso.");
        }

        OffsetDateTime now = OffsetDateTime.now();
        User user = User.builder()
                .customerId(request.customerId())
                .storeUnitId(request.storeUnitId())
                .fullName(request.fullName().trim())
                .emailAddress(normalizedEmail)
                .emailConfirmed(false)
                .passwordHash(passwordEncoder.encode(request.rawPassword()))
                .roleName(request.roleName())
                .activeAccount(request.activeAccount() == null || request.activeAccount())
                .createdByUserId(actorUserId)
                .createdAt(Instant.now())
                .build();

        User saved = userRepository.save(user);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado com id: " + id));
        return toResponse(user);
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request, Long actorUserId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado com id: " + id));

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }

        if (request.emailAddress() != null && !request.emailAddress().isBlank()) {
            String newEmail = request.emailAddress().trim().toLowerCase();
            if (!newEmail.equals(user.getEmailAddress())) {
                if (user.isEmailConfirmed()) {
                    throw new IllegalStateException("Não é possível alterar um endereço de e-mail já confirmado.");
                }
                if (userRepository.existsByEmailAddress(newEmail)) {
                    throw new IllegalArgumentException("O endereço de e-mail já está em uso.");
                }
                user.setEmailAddress(newEmail);
            }
        }

        if (request.rawPassword() != null && !request.rawPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.rawPassword()));
        }

        if (request.roleName() != null) {
            user.setRoleName(request.roleName());
        }

        if (request.activeAccount() != null) {
            user.setActiveAccount(request.activeAccount());
        }

        user.setUpdatedByUserId(actorUserId);
        user.setUpdatedAt(Instant.now());

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public void delete(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado com id: " + id));

        if (user.getCustomerId() != null) {
            throw new IllegalStateException("Usuários vinculados a cliente devem ser removidos junto com o cadastro do cliente.");
        }

        userRepository.delete(user);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getCustomerId(),
                user.getStoreUnitId(),
                user.getFullName(),
                user.getEmailAddress(),
                user.isEmailConfirmed(),
                user.getRoleName(),
                user.isActiveAccount(),
                user.getLastLoginAt(),
                user.getLastLoginIpAddress(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}