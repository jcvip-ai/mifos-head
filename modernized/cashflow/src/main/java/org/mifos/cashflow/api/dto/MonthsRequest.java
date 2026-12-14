package org.mifos.cashflow.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MonthsRequest(
        @NotNull Integer startYear,
        @NotNull @Min(1) @Max(12) Integer startMonth,
        @NotNull Double numberOfMonths) {
}
