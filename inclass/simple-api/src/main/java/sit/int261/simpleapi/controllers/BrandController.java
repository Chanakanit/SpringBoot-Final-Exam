package sit.int261.simpleapi.controllers;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/brands")
@Configuration
@EnableMethodSecurity
public class BrandController {
    @PreAuthorize("hasAuthority('brand:read')")
    @GetMapping("")
    public Object getBrands() {
        return List.of("brand-1", "brands-2");
    }

    @GetMapping("/{id}")
    public String getBrand(@PathVariable String id) {
        return "brand - " + id;
    }
}
