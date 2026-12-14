package org.mifos.cashflow.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SaveCashFlowRequest(@NotNull @Valid CashFlowDetailRequest cashFlowDetail) {
}
