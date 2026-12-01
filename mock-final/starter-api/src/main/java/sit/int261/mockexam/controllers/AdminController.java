package sit.int261.mockexam.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@EnableMethodSecurity
public class AdminController {

    // TODO (Part 2): Restrict to authority "user:manage" (both in SecurityConfig and/or @PreAuthorize)
    @PreAuthorize("hasAuthority('user:manage')")
    @GetMapping("/users")
    public ResponseEntity<List<Map<String, String>>> getUsers() {
        return ResponseEntity.ok(List.of(
                Map.of("username", "sales-a", "role", "SALES_REP"),
                Map.of("username", "finance-f", "role", "FINANCE"),
                Map.of("username", "admin-1", "role", "ADMIN")
        ));
    }
}
