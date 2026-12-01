package exam.mobile.s67130500006.dtos;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Validator ensuring all non-null order items reference distinct productIds.
 */
public class UniqueProductIdsValidator implements ConstraintValidator<UniqueProductIds, List<OrderItemRequest>> {

    @Override
    public boolean isValid(List<OrderItemRequest> items, ConstraintValidatorContext context) {
        if (items == null) {
            return true;
        }
        Set<Long> seen = new HashSet<>();
        for (OrderItemRequest item : items) {
            if (item == null || item.getProductId() == null) {
                continue;
            }
            if (!seen.add(item.getProductId())) {
                return false;
            }
        }
        return true;
    }
}
