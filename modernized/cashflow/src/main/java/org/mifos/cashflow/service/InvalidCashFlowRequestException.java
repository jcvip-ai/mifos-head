package org.mifos.cashflow.service;

/** Request that is structurally unusable or that the legacy code could only fail on (NPE etc.); maps to HTTP 400. */
public class InvalidCashFlowRequestException extends RuntimeException {
    public InvalidCashFlowRequestException(String message) {
        super(message);
    }

    public InvalidCashFlowRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
