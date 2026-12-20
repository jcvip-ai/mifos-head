package org.mifos.cashflow.web;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    static final String INVALID_REQUEST = "INVALID_REQUEST";

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> invalid(InvalidRequestException e) {
        return badRequest(e.getField());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
        return badRequest("body");
    }

    private ResponseEntity<ErrorResponse> badRequest(String field) {
        ErrorResponse.ErrorItem item = new ErrorResponse.ErrorItem(INVALID_REQUEST, null, field,
                "Invalid value for " + field);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(List.of(item)));
    }
}
