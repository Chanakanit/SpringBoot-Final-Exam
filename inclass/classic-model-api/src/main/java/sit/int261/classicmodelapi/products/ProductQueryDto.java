package sit.int261.classicmodelapi.products;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Getter
@Setter
@ToString
public class ProductQueryDto {
    private String keyword;
    private String productLine;
    private String category;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer minStock;
}
