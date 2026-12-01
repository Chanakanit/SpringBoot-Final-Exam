package exam.mobile.s67130500006.exceptions;

import org.springframework.http.HttpStatus;

public class OrderNotFoundException extends ApiException {
    public OrderNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", message);
    }
}
