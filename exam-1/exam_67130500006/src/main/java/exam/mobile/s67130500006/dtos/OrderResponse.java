package exam.mobile.s67130500006.dtos;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response DTO representing an order with customer summary and line items.
 */
public record OrderResponse(
        Long id,
        OrderCustomerSummary customer,
        List<OrderItemResponse> items,
        BigDecimal total) {
}
