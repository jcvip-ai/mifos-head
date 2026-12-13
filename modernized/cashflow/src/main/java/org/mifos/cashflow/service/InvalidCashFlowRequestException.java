package org.mifos.cashflow.service;

/** 結構錯誤或舊系統會 NPE／未處理例外的輸入；對外為 400。 */
public class InvalidCashFlowRequestException extends RuntimeException {
    public InvalidCashFlowRequestException(String message) {
        super(message);
    }

    public InvalidCashFlowRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
