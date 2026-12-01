package exam.mobile.s67130500006.dtos;

import java.math.BigDecimal;

/**
 * Line item representation embedded in an OrderResponse.
 */
public record OrderItemResponse(
        Long productId,
        String sku,
        String name,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal) {
}
