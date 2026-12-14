package org.mifos.cashflow.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CashFlowDetailRequest(
        BigDecimal totalCapital,
        BigDecimal totalLiability,
        @NotNull List<@NotNull @Valid MonthlyEntryRequest> monthlyCashFlows) {
}
