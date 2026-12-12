package org.mifos.cashflow.web;

import java.util.List;
import org.mifos.cashflow.model.CashFlowConstants;
import org.mifos.cashflow.service.InvalidCashFlowRequestException;
import org.mifos.cashflow.web.dto.CashFlowDtos.ErrorItem;
import org.mifos.cashflow.web.dto.CashFlowDtos.ValidationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/** Maps every structural problem to the single 400 body {valid=false, errors=[cashFlow.request.invalid]}. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            HttpMessageNotReadableException.class, InvalidCashFlowRequestException.class})
    public ResponseEntity<ValidationResponse> badRequest(Exception e) {
        String text = e instanceof InvalidCashFlowRequestException ? e.getMessage() : "Request is malformed or incomplete";
        ErrorItem item = new ErrorItem(CashFlowConstants.REQUEST_INVALID, List.of(), text);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ValidationResponse(false, List.of(item), null));
    }
}
