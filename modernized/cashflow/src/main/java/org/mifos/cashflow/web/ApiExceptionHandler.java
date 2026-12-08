package org.mifos.cashflow.web;

import org.mifos.cashflow.service.BadRequestException;
import org.mifos.cashflow.web.CashFlowDtos.BadRequestBody;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({BadRequestException.class, HttpMessageNotReadableException.class,
        MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
        DataIntegrityViolationException.class})
    public ResponseEntity<BadRequestBody> badRequest(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new BadRequestBody("BAD_REQUEST", e.getMessage()));
    }
}
