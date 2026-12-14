package org.mifos.cashflow.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MonthlyEntryRequest(
        @NotNull LocalDate monthDate,
        @NotNull(groups = StrictGroup.class) BigDecimal revenue,
        @NotNull(groups = StrictGroup.class) BigDecimal expense,
        String notes) {
}
