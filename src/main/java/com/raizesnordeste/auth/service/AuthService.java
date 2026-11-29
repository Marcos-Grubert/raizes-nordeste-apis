package com.raizesnordeste.auth.service;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.raizesnordeste.auth.dto.LoginRequest;
import com.raizesnordeste.auth.dto.LoginResponse;
import com.raizesnordeste.security.JwtService;
import com.raizesnordeste.user.model.User;
import com.raizesnordeste.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmailAddress(request.emailAddress())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas."));

        if (!passwordEncoder.matches(request.rawPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas.");
        }

        if (!Boolean.TRUE.equals(user.isActiveAccount())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário inativo.");
        }

        String token = jwtService.generateToken(user);
        DecodedJWT decoded = jwtService.validateAndDecode(token);
        long expiresInMs = decoded.getExpiresAt().getTime() - new Date().getTime();

        return new LoginResponse(
                token,
                "Bearer",
                Math.max(expiresInMs, 0L),
                user.getEmailAddress(),
                user.getRoleName().name()
        );
    }
}