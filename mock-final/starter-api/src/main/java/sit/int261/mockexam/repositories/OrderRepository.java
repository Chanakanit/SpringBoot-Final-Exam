package sit.int261.mockexam.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import sit.int261.mockexam.entities.Order;

public interface OrderRepository extends JpaRepository<Order, Integer> {
}
