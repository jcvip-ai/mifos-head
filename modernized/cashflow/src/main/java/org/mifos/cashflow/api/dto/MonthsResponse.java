package org.mifos.cashflow.api.dto;

import java.util.List;
import org.mifos.cashflow.model.MonthlyEntry;

public record MonthsResponse(List<MonthlyEntry> monthlyCashFlows) {
}
