package org.mifos.cashflow.model;

import java.util.List;

public record ValidationError(String code, List<Object> args, String defaultText) {

    public ValidationError(String code, List<Object> args) {
        this(code, args, code);
    }
}
