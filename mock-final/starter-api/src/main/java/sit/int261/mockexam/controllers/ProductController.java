package sit.int261.mockexam.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sit.int261.mockexam.dtos.ProductQueryDto;
import sit.int261.mockexam.entities.Product;
import sit.int261.mockexam.services.ProductService;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @GetMapping
    public ResponseEntity<Page<Product>> getProducts(
            @ModelAttribute ProductQueryDto filters,
            Pageable pageable) {
        return ResponseEntity.ok(productService.findAll(filters, pageable));
    }

    @GetMapping("/{productCode}")
    public ResponseEntity<Product> getProductByCode(@PathVariable String productCode) {
        return ResponseEntity.ok(productService.findByCode(productCode));
    }
}
