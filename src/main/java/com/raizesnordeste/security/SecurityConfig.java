package com.raizesnordeste.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/customers").permitAll()
                        .requestMatchers("/api/users", "/api/users/**").hasRole("HEADQUARTERS_MANAGER")
                        .requestMatchers("/api/customers", "/api/customers/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "CUSTOMER")
                        .requestMatchers("/api/addresses", "/api/addresses/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/units", "/api/units/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "CUSTOMER")
                        .requestMatchers("/api/units", "/api/units/**")
                        .hasRole("HEADQUARTERS_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/products", "/api/products/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "CUSTOMER")
                        .requestMatchers("/api/products", "/api/products/**")
                        .hasRole("HEADQUARTERS_MANAGER")
                        .requestMatchers("/api/orders", "/api/orders/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "CUSTOMER")
                        .requestMatchers("/api/inventories", "/api/inventories/**")
                        .hasRole("HEADQUARTERS_MANAGER")
                        .requestMatchers("/api/loyalty", "/api/loyalty/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "CUSTOMER")
                        .anyRequest().denyAll()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}