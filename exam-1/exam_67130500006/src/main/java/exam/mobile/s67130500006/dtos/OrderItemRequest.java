package exam.mobile.s67130500006.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/**
 * Request item within an order creation request.
 */
@Getter
@Setter
public class OrderItemRequest {

    @NotNull
    @Positive
    private Long productId;

    @NotNull
    @Min(1)
    @Max(20)
    private Integer quantity;
}
