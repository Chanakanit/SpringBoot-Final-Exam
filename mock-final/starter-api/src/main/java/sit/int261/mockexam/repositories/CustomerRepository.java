package sit.int261.mockexam.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import sit.int261.mockexam.entities.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Integer> {
}
