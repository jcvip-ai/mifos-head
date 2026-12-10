package org.mifos.cashflow.model;

/** 請求無效（BR6.3）：對外回 400 cashFlow.request.invalid。 */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
