package exam.mobile.s67130500006.exceptions;

import org.springframework.http.HttpStatus;

public class ProductNotFoundException extends ApiException {
    public ProductNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", message);
    }
}
