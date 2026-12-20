package org.mifos.cashflow.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class CashFlowRequests {
    private CashFlowRequests() {
    }

    public record BoundaryRequest(LocalDate firstInstallmentDate, LocalDate lastInstallmentDate) {
    }

    public record FormRequest(Integer startYear, Integer startMonth, Double numberOfMonths,
                              LocalDate firstInstallmentDate, LocalDate lastInstallmentDate, BigDecimal loanAmount,
                              Double indebtednessRatio, Boolean captureCapitalLiabilityInfo) {
    }

    public record SaveRequest(BigDecimal totalCapital, BigDecimal totalLiability,
                              List<MonthlyCashFlowItem> monthlyCashFlows) {
    }

    public record LoanDetailRequest(LocalDate disbursementDate, BigDecimal loanAmount,
                                    List<MonthlyCashFlowItem> monthlyCashFlows) {
    }

    public record LoanAccountRequest(List<MonthlyCashFlowItem> monthlyCashFlows, BigDecimal totalCapital,
                                     BigDecimal totalLiability, BigDecimal loanAmount, LocalDate disbursementDate) {
    }
}
