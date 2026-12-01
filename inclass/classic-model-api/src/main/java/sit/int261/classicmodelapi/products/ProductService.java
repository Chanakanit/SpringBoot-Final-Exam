package sit.int261.classicmodelapi.products;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import sit.int261.classicmodelapi.Product;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;

    public Page<Product> findAll(ProductQueryDto filters, Pageable pageable) {
        Specification<Product> spec = ProductSpesifications.createSpecFrom(filters);
        return productRepository.findAll(spec, pageable);
    }

    public Product findById(String productCode) {
        return productRepository.findById(productCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found: " + productCode));
    }


}
