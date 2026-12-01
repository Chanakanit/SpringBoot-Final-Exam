package exam.mobile.s67130500006.exceptions;

import org.springframework.http.HttpStatus;

public class CustomerHasOrdersException extends ApiException {
    public CustomerHasOrdersException(String message) {
        super(HttpStatus.CONFLICT, "CUSTOMER_HAS_ORDERS", message);
    }
}
