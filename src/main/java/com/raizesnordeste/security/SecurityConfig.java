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
                        // Rotas publicas
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/customers").permitAll()

                        // adminsitração global de users
                        .requestMatchers("/api/users", "/api/users/**")
                        .hasRole("HEADQUARTERS_MANAGER")

                        // permissoes para tratamento de clientes e endereços
                        .requestMatchers("/api/customers", "/api/customers/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "STORE_MANAGER", "CUSTOMER")
                        .requestMatchers("/api/addresses", "/api/addresses/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "STORE_MANAGER", "CUSTOMER")

                        //leitura para equipe e clientes, edição apenas para matriz
                        .requestMatchers(HttpMethod.GET, "/api/units", "/api/units/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "STORE_MANAGER", "ATTENDANT", "COOK", "CUSTOMER")
                        .requestMatchers("/api/units", "/api/units/**")
                        .hasRole("HEADQUARTERS_MANAGER")

                        // produtos e cardapios: leitura para todos, criação para matriz e cozinha, demais ações para matriz
                        .requestMatchers(HttpMethod.GET, "/api/products", "/api/products/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "STORE_MANAGER", "ATTENDANT", "COOK", "CUSTOMER")
                        .requestMatchers(HttpMethod.POST, "/api/products")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "COOK")
                        .requestMatchers("/api/products", "/api/products/**")
                        .hasRole("HEADQUARTERS_MANAGER")

                        // pedidos - operação multicanal (cliente, atendente, cozinha, gerente de loja e matriz)
                        .requestMatchers("/api/orders", "/api/orders/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "STORE_MANAGER", "ATTENDANT", "COOK", "CUSTOMER")

                        // estoque - gestao local e da matriz
                        .requestMatchers("/api/inventories", "/api/inventories/**")
                        .hasAnyRole("HEADQUARTERS_MANAGER", "STORE_MANAGER")

                        // fidelidade e LGPD - cliente e matriz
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