package sit.int261.mockexam.services;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import sit.int261.mockexam.dtos.ProductQueryDto;
import sit.int261.mockexam.entities.Product;
import sit.int261.mockexam.repositories.ProductRepository;
import sit.int261.mockexam.specifications.ProductSpecifications;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;

    public Page<Product> findAll(ProductQueryDto filters, Pageable pageable) {
        Specification<Product> spec = ProductSpecifications.createSpecFrom(filters);
        return productRepository.findAll(spec, pageable);
    }

    public Product findByCode(String productCode) {
        // TODO (Part 1): Find product by productCode, or throw ResponseStatusException(HttpStatus.NOT_FOUND)
        return productRepository.findById(productCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "TODO: implement findByCode"));
    }
}
