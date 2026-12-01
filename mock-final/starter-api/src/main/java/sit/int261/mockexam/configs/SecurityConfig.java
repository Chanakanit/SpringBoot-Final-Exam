package sit.int261.mockexam.configs;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Configuration
@EnableWebSecurity
// TODO (Part 2): Add @EnableMethodSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/products", "/api/products/**").permitAll()
                        .requestMatchers("/h2/**").permitAll()
                        // TODO (Part 2): Add RBAC rules for /api/customers/**, /api/orders/**, /api/admin/**
                        .requestMatchers(HttpMethod.GET, "/api/customers", "/api/customers/*")
                        .hasAuthority("customer:read")
                        .requestMatchers(HttpMethod.GET, "/api/customers/*/payments")
                        .hasAuthority("payment:read")
                        .requestMatchers(HttpMethod.PATCH, "/api/customers/*/credit-limit")
                        .hasAuthority("customer:credit:update")
                        .requestMatchers(HttpMethod.GET, "/api/orders", "/api/orders/*")
                        .hasAuthority("order:read")
                        .requestMatchers(HttpMethod.POST, "/api/orders/*/cancel")
                        .hasAuthority("order:cancel")
                        .requestMatchers(HttpMethod.GET, "/api/admin/users")
                        .hasAuthority("user:manage")
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().denyAll())
                        // and replace .anyRequest().permitAll() with .anyRequest().denyAll()
                // TODO (Part 2): Enable .oauth2ResourceServer(oauth2 -> oauth2.jwt(...))
                // and configure a JwtAuthenticationConverter bean to read the "authorities" claim
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<?> entries = jwt.getClaim("authorities");
            if (entries == null) {
                return List.of();
            }
            return entries.stream()
                    .map(entry -> {
                        if (entry instanceof String s) {
                            return s;
                        }
                        if (entry instanceof Map<?, ?> map) {
                            Object val = map.get("authority");
                            if (val == null) {
                                val = map.get("role");
                            }
                            return val != null ? val.toString() : null;
                        }
                        return null;
                    })
                    .filter(Objects::nonNull)
                    .filter(value -> !value.isBlank())
                    .map(value -> (GrantedAuthority) new SimpleGrantedAuthority(value))
                    .toList();
        });
        return converter;
    }
}
