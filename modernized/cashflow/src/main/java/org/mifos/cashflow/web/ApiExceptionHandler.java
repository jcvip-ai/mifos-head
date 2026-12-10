package org.mifos.cashflow.web;

import java.time.DateTimeException;
import org.mifos.cashflow.model.InvalidRequestException;
import org.mifos.cashflow.web.CashFlowDtos.ErrorBody;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** 請求無效 → 400；非預期錯誤 → 500；404／405／415 維持 Spring 原狀態碼。 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private final ErrorBodyFactory factory;

    public ApiExceptionHandler(ErrorBodyFactory factory) {
        this.factory = factory;
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class,
            HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
            InvalidRequestException.class, DateTimeException.class})
    ResponseEntity<ErrorBody> badRequest(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(factory.requestInvalid());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<?> unexpected(Exception e) {
        if (e instanceof ErrorResponse response) {
            return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(factory.internalError());
    }
}
