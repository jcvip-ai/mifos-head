package org.mifos.cashflow.api;

import java.time.DateTimeException;
import java.util.List;
import org.mifos.cashflow.api.dto.ErrorItem;
import org.mifos.cashflow.api.dto.ErrorsResponse;
import org.mifos.cashflow.service.CashFlowNotFoundException;
import org.mifos.cashflow.service.ErrorMessageResolver;
import org.mifos.cashflow.service.InvalidRequestException;
import org.mifos.cashflow.service.ValidationFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** One error format for every status (BR8.1, BR8.2, BR8.3). */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final ErrorMessageResolver resolver;

    public ApiExceptionHandler(ErrorMessageResolver resolver) {
        this.resolver = resolver;
    }

    @ExceptionHandler(ValidationFailedException.class)
    ResponseEntity<Object> businessValidation(ValidationFailedException ex) {
        return respond(HttpStatus.UNPROCESSABLE_ENTITY, new HttpHeaders(),
                ex.getErrors().stream().map(resolver::resolve).toList());
    }

    @ExceptionHandler({InvalidRequestException.class, DateTimeException.class})
    ResponseEntity<Object> invalid(Exception ex) {
        return respond(HttpStatus.BAD_REQUEST, new HttpHeaders(), List.of(resolver.http(400, "request")));
    }

    @ExceptionHandler(CashFlowNotFoundException.class)
    ResponseEntity<Object> notFound(CashFlowNotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, new HttpHeaders(), List.of(resolver.http(404)));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception ex) {
        LOG.error("Unexpected error", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, new HttpHeaders(), List.of(resolver.http(500)));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        ErrorItem item;
        if (statusCode.value() == 400) {
            String arg = "request";
            if (ex instanceof MethodArgumentNotValidException manv && manv.getBindingResult().getFieldError() != null) {
                FieldError fe = manv.getBindingResult().getFieldError();
                arg = fe.getField();
            }
            item = resolver.http(400, arg);
        } else {
            item = resolver.http(statusCode.value());
        }
        return respond(statusCode, headers, List.of(item));
    }

    private ResponseEntity<Object> respond(HttpStatusCode status, HttpHeaders source, List<ErrorItem> items) {
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(source);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(new ErrorsResponse(items), headers, status);
    }
}
