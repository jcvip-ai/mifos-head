package org.mifos.cashflow.service;

/** Precondition failure detected by the service layer, answered with 400. */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
