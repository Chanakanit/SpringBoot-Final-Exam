package exam.mobile.s67130500006.exceptions;

import org.springframework.http.HttpStatus;

public class CustomerNotFoundException extends ApiException {
    public CustomerNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND", message);
    }
}
