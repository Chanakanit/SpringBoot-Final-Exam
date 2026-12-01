package exam.mobile.s67130500006.services;

import exam.mobile.s67130500006.dtos.CustomerRequest;
import exam.mobile.s67130500006.dtos.CustomerResponse;
import exam.mobile.s67130500006.entities.Customer;
import exam.mobile.s67130500006.exceptions.CustomerHasOrdersException;
import exam.mobile.s67130500006.exceptions.CustomerNotFoundException;
import exam.mobile.s67130500006.exceptions.DuplicateEmailException;
import exam.mobile.s67130500006.exceptions.InvalidRequestException;
import exam.mobile.s67130500006.repositories.CustomerRepository;
import exam.mobile.s67130500006.repositories.ShopOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service handling customer CRUD and business validations.
 */
@Service
@RequiredArgsConstructor
public class CustomersService {

    private final CustomerRepository customerRepository;
    private final ShopOrderRepository shopOrderRepository;

    private void validatePositiveId(Long id) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException("Customer id must be a positive integer");
        }
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAddress()
        );
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {
        return customerRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {
        validatePositiveId(id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found: " + id));
        return toResponse(customer);
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email already exists");
        }
        Customer customer = new Customer();
        customer.setName(request.getName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());
        customer.setAddress(request.getAddress());
        Customer saved = customerRepository.saveAndFlush(customer);
        return toResponse(saved);
    }

    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        validatePositiveId(id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found: " + id));
        if (customerRepository.existsByEmailAndIdNot(request.getEmail(), id)) {
            throw new DuplicateEmailException("Email already exists");
        }
        customer.setName(request.getName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());
        customer.setAddress(request.getAddress());
        Customer saved = customerRepository.saveAndFlush(customer);
        return toResponse(saved);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        validatePositiveId(id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found: " + id));
        if (shopOrderRepository.existsByCustomerId(id)) {
            throw new CustomerHasOrdersException("Customer has existing orders");
        }
        customerRepository.delete(customer);
        customerRepository.flush();
    }
}
