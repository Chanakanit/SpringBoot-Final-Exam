package exam.mobile.s67130500006.exceptions;

import org.springframework.http.HttpStatus;

public class DuplicateEmailException extends ApiException {
    public DuplicateEmailException(String message) {
        super(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", message);
    }
}
