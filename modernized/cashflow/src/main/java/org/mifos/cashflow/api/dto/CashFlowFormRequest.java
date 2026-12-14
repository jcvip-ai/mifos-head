package org.mifos.cashflow.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;

/** Shared by validate and transform. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CashFlowFormRequest(
        Boolean captureCapitalLiabilityInfo,
        Double loanAmount,
        Double indebtednessRatio,
        @Valid CashFlowDetailRequest cashFlowDetail) {
}
