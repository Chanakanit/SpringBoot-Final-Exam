package sit.int261.classicmodelapi.products;

import org.springframework.data.jpa.domain.Specification;
import sit.int261.classicmodelapi.Product;

import java.math.BigDecimal;

public class ProductSpesifications {
    public static Specification<Product> hasNameLike(String keyword) {
        if (keyword == null || keyword.isBlank()) return null;

        String matched = "%" + keyword.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("productName")), matched),
                cb.like(cb.lower(root.get("productVendor")), matched)
        );
    }

    public static Specification<Product> priceBetween(BigDecimal min, BigDecimal max) {
        return (root, query, cb) -> {
            if (min == null && max == null)
                return null;
            if (min != null && max != null)
                return cb.between(root.get("buyPrice"), min, max);
            if (min != null)
                return cb.greaterThanOrEqualTo(root.get("buyPrice"), min);

            return cb.lessThanOrEqualTo(root.get("buyPrice"), max);
        };
    }

    public static Specification<Product> createSpecFrom(ProductQueryDto filterDto) {
        return hasNameLike(filterDto.getKeyword())
                .and(priceBetween(filterDto.getMinPrice(), filterDto.getMaxPrice()));
    }

//    public static Specification<Product> createSpecFrom(ProductQueryDto filterDto) {
//        return hasNameLike(filterDto.getKeyword())
//                .and(priceBetween(filterDto.getMinPrice(), filterDto.getMaxPrice()))
//                .and(hasMinStock(filterDto.getMinStock()));
//    }
}
