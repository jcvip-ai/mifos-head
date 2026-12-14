package org.mifos.cashflow.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Legacy: serviceInterfaces/.../CashFlowDetail.java:53-61 (cumulative formula). */
public record CashFlowData(BigDecimal totalCapital, BigDecimal totalLiability, List<MonthlyEntry> monthlyCashFlows) {

    /** BR2.3: capital 0, liability 0, no months. */
    public static CashFlowData empty() {
        return new CashFlowData(BigDecimal.ZERO, BigDecimal.ZERO, List.of());
    }

    /** BR4.1: sum of (revenue - expense) of all months dated on or before the given date. */
    public BigDecimal cumulativeAt(LocalDate date) {
        BigDecimal cumulative = BigDecimal.ZERO;
        for (MonthlyEntry e : monthlyCashFlows) {
            if (!e.monthDate().isAfter(date)) {
                cumulative = cumulative.add(e.revenue().subtract(e.expense()));
            }
        }
        return cumulative;
    }

    /** DET:79-81 */
    @JsonIgnore
    public boolean shouldValidateIndebtednessRate() {
        return totalCapital != null && totalCapital.compareTo(BigDecimal.ZERO) > 0 && totalLiability != null;
    }
}
