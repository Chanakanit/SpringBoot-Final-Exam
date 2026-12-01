package exam.mobile.s67130500006.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base runtime exception for domain and request validation errors mapped to ErrorResponse.
 */
@Getter
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
