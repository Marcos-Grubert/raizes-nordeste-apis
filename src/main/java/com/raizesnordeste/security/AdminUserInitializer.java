package com.raizesnordeste.security;

import com.raizesnordeste.user.model.User;
import com.raizesnordeste.user.model.UserRole;
import com.raizesnordeste.user.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminUserInitializer {

    private static final String ADMIN_EMAIL = "admin@raizesdonordeste.com";
    private static final String ADMIN_NAME = "Administrador Matriz";
    private static final String ADMIN_RAW_PASSWORD = "adminadmin";

    @Bean
    public CommandLineRunner seedAdminUser(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            if (userRepository.findByEmailAddress(ADMIN_EMAIL).isPresent()) {
                return;
            }

            User admin = new User();
            admin.setFullName(ADMIN_NAME);
            admin.setEmailAddress(ADMIN_EMAIL);
            admin.setPasswordHash(passwordEncoder.encode(ADMIN_RAW_PASSWORD));
            admin.setRoleName(UserRole.HEADQUARTERS_MANAGER);
            admin.setActiveAccount(true);

            userRepository.save(admin);
        };
    }
}