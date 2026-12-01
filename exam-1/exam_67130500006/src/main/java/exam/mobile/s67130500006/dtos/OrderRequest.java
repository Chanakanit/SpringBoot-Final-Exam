package exam.mobile.s67130500006.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Request payload for creating a shop order.
 */
@Getter
@Setter
public class OrderRequest {

    @NotNull
    @Positive
    private Long customerId;

    @NotNull
    @Size(min = 1, max = 10)
    @UniqueProductIds
    private List<@NotNull @Valid OrderItemRequest> items;
}
