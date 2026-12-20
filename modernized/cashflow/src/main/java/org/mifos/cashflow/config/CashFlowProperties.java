package org.mifos.cashflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Replaces the hard-coded values of the legacy CashFlowConstants (EXTRA_DURATION_FOR_CASH_FLOW_SCHEDULE, notes 300). */
@ConfigurationProperties(prefix = "cashflow")
public record CashFlowProperties(
        @DefaultValue("1") int extensionMonths,
        @DefaultValue("300") int notesMaxLength,
        @DefaultValue("2") int indebtednessRatioScale,
        @DefaultValue("2") int repaymentCapacityScale) {
}
