package org.mifos.cashflow.web;

import java.util.List;

public record ErrorResponse(List<ErrorItem> errors) {
    public record ErrorItem(String code, List<Object> args, String field, String message) {
    }
}
