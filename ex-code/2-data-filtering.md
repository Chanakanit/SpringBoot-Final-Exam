# 2. Data Filtering (JPA Specification + Pagination)

## 2.1 โครง 4 ไฟล์

```java
// 1) Repository
public interface ProductRepository
        extends JpaRepository<Product, String>, JpaSpecificationExecutor<Product> {
}

// 2) Filter DTO (ใช้ @Getter @Setter)
@Getter @Setter
public class ProductQueryDto {
    private String keyword;
    private String productLine;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer minStock;
}

// 3) Controller
@GetMapping("/api/products")
public ResponseEntity<Page<Product>> getProducts(
        @ModelAttribute ProductQueryDto filters,
        Pageable pageable) {
    return ResponseEntity.ok(productService.findAll(filters, pageable));
}

// 4) Service
public Page<Product> findAll(ProductQueryDto filters, Pageable pageable) {
    return productRepository.findAll(ProductSpecifications.createSpecFrom(filters), pageable);
}
```

---

## 2.2 `ProductSpecifications.java` (Pattern หลัก)

> **กฎเหล็ก:** เอา `if (... == null) return null;` ไว้ **ข้างใน** `(root, query, cb) -> { ... }` เสมอ กัน `NullPointerException`

```java
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import sit.int261.mockexam.dtos.ProductQueryDto;
import sit.int261.mockexam.entities.Product;
import sit.int261.mockexam.entities.ProductLine;

import java.math.BigDecimal;

public final class ProductSpecifications {
    private ProductSpecifications() {}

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
            if (productLine == null || productLine.isBlank()) return null;
            Join<Product, ProductLine> lineJoin = root.join("productLine", JoinType.INNER);
            return cb.equal(cb.lower(lineJoin.get("productLine")), productLine.trim().toLowerCase());
        };
    }

    public static Specification<Product> priceBetween(BigDecimal min, BigDecimal max) {
        return (root, query, cb) -> {
            if (min == null && max == null) return null;
            if (min != null && max != null) return cb.between(root.get("buyPrice"), min, max);
            if (min != null) return cb.greaterThanOrEqualTo(root.get("buyPrice"), min);
            return cb.lessThanOrEqualTo(root.get("buyPrice"), max);
        };
    }

    public static Specification<Product> hasMinStock(Integer minStock) {
        return (root, query, cb) -> {
            if (minStock == null) return null;
            return cb.ge(root.get("quantityInStock"), minStock); // ใช้กับ Short/Integer ได้เลย
        };
    }

    public static Specification<Product> createSpecFrom(ProductQueryDto dto) {
        if (dto == null) return Specification.unrestricted();
        return hasNameLike(dto.getKeyword())
                .and(hasProductLine(dto.getProductLine()))
                .and(priceBetween(dto.getMinPrice(), dto.getMaxPrice()))
                .and(hasMinStock(dto.getMinStock()));
    }
}
```

---

## 2.3 สรุปคำสั่ง `CriteriaBuilder` (`cb`) แบบบรรทัดเดียว

| เงื่อนไข | โค้ด |
| :--- | :--- |
| เท่ากัน (ไม่สนตัวพิมพ์) | `cb.equal(cb.lower(root.get("field")), val.trim().toLowerCase())` |
| ไม่เท่ากัน | `cb.notEqual(root.get("status"), "Cancelled")` |
| มีคำนี้อยู่ (`LIKE %...%`) | `cb.like(cb.lower(root.get("field")), "%" + kw.trim().toLowerCase() + "%")` |
| ขึ้นต้นด้วย (`LIKE ...%`) | `cb.like(cb.lower(root.get("field")), kw.trim().toLowerCase() + "%")` |
| มากกว่าเท่ากับ / น้อยกว่าเท่ากับ (เลข) | `cb.ge(root.get("qty"), min)` / `cb.le(root.get("qty"), max)` |
| มากกว่าเท่ากับ / น้อยกว่าเท่ากับ (`Comparable`/วันที่) | `cb.greaterThanOrEqualTo(root.get("date"), from)` / `cb.lessThanOrEqualTo(...)` |
| ช่วง (`BETWEEN`) | `cb.between(root.get("buyPrice"), min, max)` |
| `AND` / `OR` / `NOT` | `cb.and(p1, p2)` / `cb.or(p1, p2)` / `cb.not(p1)` |
| `NULL` / `NOT NULL` | `cb.isNull(root.get("field"))` / `cb.isNotNull(root.get("field"))` |
| อยู่ในรายการ (`IN`) | `root.get("status").in(List.of("In Process", "Shipped"))` |
