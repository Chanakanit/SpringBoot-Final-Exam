package sit.int261.mockexam.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import sit.int261.mockexam.entities.Payment;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByCustomerCustomerNumber(Integer customerNumber);
}
