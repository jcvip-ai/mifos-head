package org.mifos.cashflow.model;

import java.util.List;

public record ValidationError(String code, List<String> args, String defaultText) {
}
