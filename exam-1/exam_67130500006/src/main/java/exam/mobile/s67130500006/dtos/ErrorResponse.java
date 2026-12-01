package exam.mobile.s67130500006.dtos;

import java.util.List;

/**
 * Standard API error response payload.
 */
public record ErrorResponse(
        int status,
        String code,
        String message,
        String path,
        List<FieldErrorItem> fieldErrors) {
}
