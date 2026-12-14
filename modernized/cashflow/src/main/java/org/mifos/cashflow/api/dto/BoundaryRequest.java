package org.mifos.cashflow.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BoundaryRequest(@NotNull LocalDate firstDueDate, @NotNull LocalDate lastDueDate) {
}
