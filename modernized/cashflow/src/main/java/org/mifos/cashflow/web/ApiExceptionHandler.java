package org.mifos.cashflow.web;

import java.util.List;
import org.mifos.cashflow.model.CashFlowConstants;
import org.mifos.cashflow.service.InvalidCashFlowRequestException;
import org.mifos.cashflow.web.dto.CashFlowDtos.ErrorItem;
import org.mifos.cashflow.web.dto.CashFlowDtos.ValidationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/** 統一 400 格式（BR6.2）；404、405、415 等維持 Spring 原狀態碼。 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            HttpMessageNotReadableException.class, InvalidCashFlowRequestException.class})
    public ResponseEntity<ValidationResponse> badRequest(Exception e) {
        return ResponseEntity.badRequest().body(body(CashFlowConstants.REQUEST_INVALID, "Invalid request"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> fallback(Exception e) {
        if (e instanceof ErrorResponse er) {
            return ResponseEntity.status(er.getStatusCode()).headers(er.getHeaders()).body(er.getBody());
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(body(CashFlowConstants.INTERNAL_ERROR, "Unexpected error"));
    }

    private static ValidationResponse body(String code, String message) {
        return new ValidationResponse(false, List.of(new ErrorItem(code, List.of(), message)), null);
    }
}
