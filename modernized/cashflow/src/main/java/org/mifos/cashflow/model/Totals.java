package org.mifos.cashflow.model;

import java.math.BigDecimal;

public record Totals(BigDecimal totalExpenses, BigDecimal totalRevenues) {
}
