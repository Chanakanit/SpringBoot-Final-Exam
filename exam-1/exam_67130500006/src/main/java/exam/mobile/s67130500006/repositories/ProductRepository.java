package exam.mobile.s67130500006.repositories;

import exam.mobile.s67130500006.entities.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
