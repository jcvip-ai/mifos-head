package org.mifos.cashflow.validation;

import java.util.List;

public record ValidationError(String code, List<Object> args, String defaultText) {
}
