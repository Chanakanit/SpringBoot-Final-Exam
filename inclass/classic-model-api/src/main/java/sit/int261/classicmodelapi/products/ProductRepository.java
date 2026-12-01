package sit.int261.classicmodelapi.products;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import sit.int261.classicmodelapi.Product;

public interface ProductRepository extends
        JpaRepository<Product, String>, JpaSpecificationExecutor<Product> {

}
