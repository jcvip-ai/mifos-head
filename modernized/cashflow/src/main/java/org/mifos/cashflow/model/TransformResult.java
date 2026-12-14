package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

public record TransformResult(List<MonthlyDetail> monthlyCashFlow, BigDecimal totalCapital, BigDecimal totalLiability) {
}
