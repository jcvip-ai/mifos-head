package org.mifos.cashflow.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MonthlyDetailsRequest(
        @NotNull LocalDate disbursementDate,
        @Valid CashFlowDetailRequest cashFlowDetail,
        Double loanAmount) {
}
