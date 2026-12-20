package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanSetup(LocalDate firstInstallmentDate, LocalDate lastInstallmentDate,
        boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, BigDecimal indebtednessRatio,
        BigDecimal repaymentCapacity) {
}
