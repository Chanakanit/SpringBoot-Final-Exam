package sit.int261.mockexam.services;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import sit.int261.mockexam.entities.Order;
import sit.int261.mockexam.repositories.OrderRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@EnableMethodSecurity
public class OrderService {
    private final OrderRepository orderRepository;

    // TODO (Part 2): Add @PreAuthorize("hasAuthority('order:read')")
    @PreAuthorize("hasAuthority('order:read')")
    public List<Order> findAll() {
        return orderRepository.findAll();
    }

    // TODO (Part 2): Add @PreAuthorize("hasAuthority('order:read')")
    @PreAuthorize("hasAuthority('order:read')")
    public Order findById(Integer orderNumber) {
        return orderRepository.findById(orderNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found: " + orderNumber));
    }

    // TODO (Part 2): Add @PreAuthorize("hasAuthority('order:cancel')")
    @PreAuthorize("hasAuthority('order:cancel')")
    public Order cancelOrder(Integer orderNumber) {
        Order order = findById(orderNumber);
        // TODO (Part 2): Enforce business rule - only orders with status "In Process" can be cancelled;
        // otherwise throw ResponseStatusException(HttpStatus.CONFLICT, "...")
        if (!"In Process".equals(order.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only 'In Process' orders can be cancelled"
            );
        }
        order.setStatus("Cancelled");
        return orderRepository.save(order);
    }
}
