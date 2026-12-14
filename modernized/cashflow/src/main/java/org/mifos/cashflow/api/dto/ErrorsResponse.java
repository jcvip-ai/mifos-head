package org.mifos.cashflow.api.dto;

import java.util.List;

public record ErrorsResponse(List<ErrorItem> errors) {
}
