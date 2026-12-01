package exam.mobile.s67130500006.repositories;

import exam.mobile.s67130500006.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findAllByOrderByIdAsc();
    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
