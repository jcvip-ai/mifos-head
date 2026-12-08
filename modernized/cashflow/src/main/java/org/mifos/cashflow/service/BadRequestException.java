package org.mifos.cashflow.service;

/** 請求內容違反業務前置條件（BR7.3）；由 web 層轉成 400。 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
