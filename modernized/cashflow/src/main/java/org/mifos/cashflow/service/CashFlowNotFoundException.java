package org.mifos.cashflow.service;

public class CashFlowNotFoundException extends RuntimeException {
    public CashFlowNotFoundException(Integer id) {
        super("cash flow " + id + " not found");
    }
}
