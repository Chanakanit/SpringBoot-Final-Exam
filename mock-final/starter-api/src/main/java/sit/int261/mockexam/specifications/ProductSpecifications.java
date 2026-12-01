package sit.int261.mockexam.specifications;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import sit.int261.mockexam.dtos.ProductQueryDto;
import sit.int261.mockexam.entities.Product;
import sit.int261.mockexam.entities.ProductLine;

import java.math.BigDecimal;

public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> hasNameLike(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) return null;

            String matched = "%" + keyword.trim().toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("productName")), matched),
                    cb.like(cb.lower(root.get("productVendor")), matched)
            );
        };
    }

    public static Specification<Product> hasProductLine(String productLine) {
        return (root, query, cb) -> {
            if (productLine == null || productLine.isBlank()) {
                return null;
            }
            Join<Product, ProductLine> lineJoin = root.join("productLine", JoinType.INNER);
            return cb.equal(cb.lower(lineJoin.get("productLine")), productLine.trim().toLowerCase());
        };
    }

    public static Specification<Product> priceBetween(BigDecimal min, BigDecimal max) {
        // TODO (Part 1): Filter buyPrice between min and max (support min-only, max-only, or both)
        // Return null from toPredicate() when both min and max are null
        return (root, query, cb) -> {
            if (min == null && max == null) return null;
            if (min != null && max != null) return cb.between(root.get("buyPrice"), min, max);
            if (min != null ) return cb.ge(root.get("buyPrice"), min);
            return cb.le(root.get("buyPrice"), max);
        };
    }

    public static Specification<Product> hasMinStock(Integer minStock) {
        return (root, query, cb) -> {
            if (minStock == null) return null;
            return cb.ge(root.get("quantityInStock"), minStock);
        };
    }

    public static Specification<Product> createSpecFrom(ProductQueryDto filterDto) {
        // TODO (Part 1): Combine all 4 specifications safely (must NOT throw NullPointerException when filters are omitted)
        return hasNameLike(filterDto.getKeyword())
                .and(hasProductLine(filterDto.getProductLine()))
                .and(priceBetween(filterDto.getMinPrice(), filterDto.getMaxPrice()))
                .and(hasMinStock(filterDto.getMinStock()));
    }
}
