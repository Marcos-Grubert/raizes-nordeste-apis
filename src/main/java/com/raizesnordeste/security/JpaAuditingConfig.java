package com.raizesnordeste.security;

import com.raizesnordeste.user.model.User;
import com.raizesnordeste.user.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {

    @Bean
    public AuditorAware<Long> auditorProvider(UserRepository userRepository) {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
                return Optional.empty();
            }

            if (auth.getPrincipal() instanceof User user) {
                return Optional.ofNullable(user.getId());
            }

            // Se o principal for o e-mail (subject do JWT)
            String email = auth.getName();
            if (email != null) {
                return userRepository.findByEmailAddress(email).map(User::getId);
            }

            return Optional.empty();
        };
    }
}