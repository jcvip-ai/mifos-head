package org.mifos.cashflow.model;

import java.math.BigDecimal;

public record CashFlowTotals(BigDecimal totalExpenses, BigDecimal totalRevenues) {
}
