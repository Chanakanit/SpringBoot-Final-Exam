# 1. Authentication & Authorization (JWT RS256 + RBAC)

## 1.1 `application.properties`

```properties
# กรณีได้ Public Key (.pem) จากอาจารย์
spring.security.oauth2.resourceserver.jwt.public-key-location=classpath:certs/public.pem
spring.security.oauth2.resourceserver.jwt.jws-algorithms=RS256

# ใส่เฉพาะเมื่อโจทย์บอก aud (หรือ decode token แล้วเห็น claim "aud")
spring.security.oauth2.resourceserver.jwt.audiences=int261-api

# กรณีได้ JWKS URL แทนไฟล์ .pem
# spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:9091/api/auth/jwks
# spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:9091
```

---

## 1.2 `SecurityConfig.java`

```java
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
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // กัน 404/409 โดน denyAll() กลบเป็น 401/403
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        // Public endpoints (วางก่อน rules อื่น)
                        .requestMatchers("/api/products", "/api/products/**").permitAll()
                        .requestMatchers("/h2/**").permitAll()

                        // Protected endpoints (อย่าเว้น space ใน path/authority)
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

                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<?> entries = jwt.getClaim("authorities");
            if (entries == null) return List.of();
            return entries.stream()
                    .map(entry -> {
                        if (entry instanceof String s) return s;
                        if (entry instanceof Map<?, ?> map) {
                            Object val = map.get("authority") != null ? map.get("authority") : map.get("role");
                            return val != null ? val.toString() : null;
                        }
                        return null;
                    })
                    .filter(Objects::nonNull)
                    .filter(v -> !v.isBlank())
                    .map(v -> (GrantedAuthority) new SimpleGrantedAuthority(v))
                    .toList();
        });
        return converter;
    }
}
```

---

## 1.3 HTTP Rules vs `@PreAuthorize`

| เงื่อนไข | `SecurityConfig` | `@PreAuthorize(...)` (บน Service / Controller) |
| :--- | :--- | :--- |
| มี 1 authority | `.hasAuthority("order:read")` | `@PreAuthorize("hasAuthority('order:read')")` |
| มี 1 ในหลายตัว | `.hasAnyAuthority("a", "b")` | `@PreAuthorize("hasAnyAuthority('a', 'b')")` |
| เช็ก Role (prefix `ROLE_`) | `.hasRole("ADMIN")` | `@PreAuthorize("hasRole('ADMIN')")` |
| เช็กหลาย Role | `.hasAnyRole("SALES_REP", "FINANCE")` | `@PreAuthorize("hasAnyRole('SALES_REP', 'FINANCE')")` |
| แค่มี Token | `.authenticated()` | `@PreAuthorize("isAuthenticated()")` |

---

## 1.4 Business Rule Status Codes

```java
throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "...");  // 400
throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "..."); // 401
throw new ResponseStatusException(HttpStatus.FORBIDDEN, "...");    // 403
throw new ResponseStatusException(HttpStatus.NOT_FOUND, "...");    // 404
throw new ResponseStatusException(HttpStatus.CONFLICT, "...");     // 409
```
