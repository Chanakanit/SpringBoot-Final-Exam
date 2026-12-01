package exam.mobile.s67130500006.exceptions;

import org.springframework.http.HttpStatus;

public class ProductUnavailableException extends ApiException {
    public ProductUnavailableException(String message) {
        super(HttpStatus.CONFLICT, "PRODUCT_UNAVAILABLE", message);
    }
}
