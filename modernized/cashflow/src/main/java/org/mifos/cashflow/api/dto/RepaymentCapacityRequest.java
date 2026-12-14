package org.mifos.cashflow.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RepaymentCapacityRequest(
        @NotNull BigDecimal totalRevenues,
        @NotNull BigDecimal totalExpenses,
        @NotNull BigDecimal loanAmount,
        @NotNull BigDecimal totalInstallmentAmount) {
}
