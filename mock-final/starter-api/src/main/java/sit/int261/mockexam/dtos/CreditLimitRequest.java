package sit.int261.mockexam.dtos;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CreditLimitRequest {
    private BigDecimal creditLimit;
}
