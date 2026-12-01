package sit.int261.mockexam.dtos;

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
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer minStock;
}
