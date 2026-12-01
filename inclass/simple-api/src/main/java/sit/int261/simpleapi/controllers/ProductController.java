package sit.int261.simpleapi.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    @GetMapping("")
    public Object getBrands() {
        return List.of("Product-1", "Product-2");
    }

    @GetMapping("/{id}")
    public String getBrand(@PathVariable String id) {
        return "Product -" + id;
    }
}
