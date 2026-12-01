package sit.int261.mockexam.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sit.int261.mockexam.dtos.CreditLimitRequest;
import sit.int261.mockexam.entities.Customer;
import sit.int261.mockexam.entities.Payment;
import sit.int261.mockexam.services.CustomerService;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {
    private final CustomerService customerService;

    @GetMapping
    public ResponseEntity<List<Customer>> getCustomers() {
        return ResponseEntity.ok(customerService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Customer> getCustomer(@PathVariable Integer id) {
        return ResponseEntity.ok(customerService.findById(id));
    }

    @GetMapping("/{id}/payments")
    public ResponseEntity<List<Payment>> getCustomerPayments(@PathVariable Integer id) {
        return ResponseEntity.ok(customerService.findPaymentsByCustomer(id));
    }

    @PatchMapping("/{id}/credit-limit")
    public ResponseEntity<Customer> updateCreditLimit(
            @PathVariable Integer id,
            @RequestBody CreditLimitRequest request) {
        return ResponseEntity.ok(customerService.updateCreditLimit(id, request.getCreditLimit()));
    }
}
