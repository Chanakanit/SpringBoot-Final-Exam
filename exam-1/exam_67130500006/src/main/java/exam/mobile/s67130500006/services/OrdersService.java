package exam.mobile.s67130500006.services;

import exam.mobile.s67130500006.dtos.OrderCustomerSummary;
import exam.mobile.s67130500006.dtos.OrderItemRequest;
import exam.mobile.s67130500006.dtos.OrderItemResponse;
import exam.mobile.s67130500006.dtos.OrderRequest;
import exam.mobile.s67130500006.dtos.OrderResponse;
import exam.mobile.s67130500006.entities.Customer;
import exam.mobile.s67130500006.entities.OrderDetail;
import exam.mobile.s67130500006.entities.Product;
import exam.mobile.s67130500006.entities.ShopOrder;
import exam.mobile.s67130500006.exceptions.CustomerNotFoundException;
import exam.mobile.s67130500006.exceptions.InvalidRequestException;
import exam.mobile.s67130500006.exceptions.OrderNotFoundException;
import exam.mobile.s67130500006.exceptions.ProductNotFoundException;
import exam.mobile.s67130500006.exceptions.ProductUnavailableException;
import exam.mobile.s67130500006.repositories.CustomerRepository;
import exam.mobile.s67130500006.repositories.ProductRepository;
import exam.mobile.s67130500006.repositories.ShopOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Service handling order retrieval, filtering, atomic creation, and deletion.
 */
@Service
@RequiredArgsConstructor
public class OrdersService {

    private final ShopOrderRepository shopOrderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    private void validatePositiveId(Long id) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException("Order id must be a positive integer");
        }
    }

    private Long parseCustomerIdFilter(String raw) {
        if (raw == null) {
            return null;
        }
        if (!raw.matches("[0-9]+")) {
            throw new InvalidRequestException("customerId must be a positive integer");
        }
        long parsed;
        try {
            parsed = Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new InvalidRequestException("customerId is out of range");
        }
        if (parsed <= 0) {
            throw new InvalidRequestException("customerId must be greater than 0");
        }
        return parsed;
    }

    private BigDecimal parseMinTotalFilter(String raw) {
        if (raw == null) {
            return null;
        }
        if (!raw.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new InvalidRequestException("minTotal must be a non-negative decimal with up to 2 decimal places");
        }
        return new BigDecimal(raw);
    }

    private OrderResponse toResponse(ShopOrder order) {
        Customer customer = order.getCustomer();
        OrderCustomerSummary customerSummary = new OrderCustomerSummary(
                customer.getId(),
                customer.getName(),
                customer.getEmail()
        );
        List<OrderItemResponse> items = order.getDetails().stream()
                .map(detail -> {
                    BigDecimal unitPrice = detail.getUnitPrice();
                    BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(detail.getQuantity()));
                    Product product = detail.getProduct();
                    return new OrderItemResponse(
                            product.getId(),
                            product.getSku(),
                            product.getName(),
                            detail.getQuantity(),
                            unitPrice,
                            lineTotal
                    );
                })
                .toList();
        return new OrderResponse(order.getId(), customerSummary, items, order.getTotal());
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(String customerIdRaw, String minTotalRaw) {
        Long customerId = parseCustomerIdFilter(customerIdRaw);
        BigDecimal minTotal = parseMinTotalFilter(minTotalRaw);

        Specification<ShopOrder> spec = (root, query, cb) -> cb.conjunction();
        if (customerId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("customer").get("id"), customerId));
        }
        if (minTotal != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("total"), minTotal));
        }

        return shopOrderRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        validatePositiveId(id);
        ShopOrder order = shopOrderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + id));
        return toResponse(order);
    }

    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found: " + request.getCustomerId()));

        ShopOrder order = new ShopOrder();
        order.setCustomer(customer);

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest item : request.getItems()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException("Product not found: " + item.getProductId()));
            if (!product.isActive()) {
                throw new ProductUnavailableException("Product is unavailable: " + item.getProductId());
            }

            BigDecimal unitPrice = product.getUnitPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
            total = total.add(lineTotal);

            OrderDetail detail = new OrderDetail();
            detail.setOrder(order);
            detail.setProduct(product);
            detail.setQuantity(item.getQuantity());
            detail.setUnitPrice(unitPrice);
            order.getDetails().add(detail);
        }

        order.setTotal(total);
        ShopOrder saved = shopOrderRepository.saveAndFlush(order);
        return toResponse(saved);
    }

    @Transactional
    public void deleteOrder(Long id) {
        validatePositiveId(id);
        ShopOrder order = shopOrderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + id));
        shopOrderRepository.delete(order);
        shopOrderRepository.flush();
    }
}
