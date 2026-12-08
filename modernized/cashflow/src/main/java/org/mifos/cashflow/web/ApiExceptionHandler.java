package org.mifos.cashflow.web;

import java.time.DateTimeException;
import org.mifos.cashflow.model.InvalidRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    private final ErrorBodyFactory factory;

    public ApiExceptionHandler(ErrorBodyFactory factory) {
        this.factory = factory;
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class,
            HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
            InvalidRequestException.class, DateTimeException.class})
    public ResponseEntity<ErrorBodyFactory.ErrorBody> badRequest(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(factory.requestInvalid());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> fallback(Exception e) {
        if (e instanceof ErrorResponse er) {
            // 404、405、415 等框架已有明確狀態的例外，維持原狀態
            return ResponseEntity.status(er.getStatusCode()).body(er.getBody());
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(factory.internalError());
    }
}
