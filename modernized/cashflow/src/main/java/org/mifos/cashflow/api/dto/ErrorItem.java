package org.mifos.cashflow.api.dto;

import java.util.List;

public record ErrorItem(String code, List<Object> args, String message) {
}
