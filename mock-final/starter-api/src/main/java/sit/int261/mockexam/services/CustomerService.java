package sit.int261.mockexam.services;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import sit.int261.mockexam.entities.Customer;
import sit.int261.mockexam.entities.Payment;
import sit.int261.mockexam.repositories.CustomerRepository;
import sit.int261.mockexam.repositories.PaymentRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@EnableMethodSecurity
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final PaymentRepository paymentRepository;

    // TODO (Part 2): Add @PreAuthorize("hasAuthority('customer:read')")
    @PreAuthorize("hasAuthority('customer:read')")
    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    // TODO (Part 2): Add @PreAuthorize("hasAuthority('customer:read')")
    @PreAuthorize("hasAuthority('customer:read')")
    public Customer findById(Integer customerNumber) {
        return customerRepository.findById(customerNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found: " + customerNumber));
    }

    // TODO (Part 2): Add @PreAuthorize("hasAuthority('payment:read')")
    @PreAuthorize("hasAuthority('payment:read')")
    public List<Payment> findPaymentsByCustomer(Integer customerNumber) {
        if (!customerRepository.existsById(customerNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Customer not found: " + customerNumber);
        }
        return paymentRepository.findByCustomerCustomerNumber(customerNumber);
    }

    // TODO (Part 2): Add @PreAuthorize("hasAuthority('customer:credit:update')")
    @PreAuthorize("hasAuthority('customer:credit:update')")
    public Customer updateCreditLimit(Integer customerNumber, BigDecimal creditLimit) {
        Customer customer = findById(customerNumber);
        customer.setCreditLimit(creditLimit);
        return customerRepository.save(customer);
    }
}
