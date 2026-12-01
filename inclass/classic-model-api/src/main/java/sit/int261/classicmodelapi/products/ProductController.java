package sit.int261.classicmodelapi.products;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sit.int261.classicmodelapi.Product;


@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @GetMapping
    public ResponseEntity<?> getProducts(Pageable pageable,
                                         @ModelAttribute ProductQueryDto filters) {
        return ResponseEntity.ok().body(productService.findAll(filters, pageable));
    }

    @GetMapping("/{productCode}")
    public ResponseEntity<Product> getProductByCode(@PathVariable String productCode) {
        return ResponseEntity.ok(productService.findById(productCode));
    }
}
