package sit.int261.mockexam.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import sit.int261.mockexam.entities.Product;

public interface ProductRepository
        extends JpaRepository<Product, String>, JpaSpecificationExecutor<Product> {
}
