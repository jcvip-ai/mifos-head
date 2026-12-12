package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.model.CumulativeLine;
import org.mifos.cashflow.model.MonthLine;
import org.springframework.stereotype.Component;

/** Legacy CashFlowDetail.getCumulativeCashFlowForMonth plus the disbursement-month adjustment of the controller. */
@Component
public class CumulativeCashFlowCalculator {

    /** Sum of (revenue - expense) over all months dated on or before {@code upTo}. Null amounts are not allowed. */
    public BigDecimal cumulativeUpTo(List<MonthLine> months, LocalDate upTo) {
        BigDecimal cumulative = BigDecimal.ZERO;
        for (MonthLine line : months) {
            if (line.month().compareTo(upTo) <= 0) {
                cumulative = cumulative.add(line.revenue().subtract(line.expense()));
            }
        }
        return cumulative;
    }

    /** BR5.2: cumulative per month, without any loan amount; null revenue or expense is rejected. */
    public List<CumulativeLine> cumulativeLines(List<MonthLine> months) {
        for (MonthLine line : months) {
            if (line.revenue() == null || line.expense() == null) {
                throw new InvalidCashFlowRequestException("revenue and expense are required to compute cumulative cash flow");
            }
        }
        List<CumulativeLine> result = new ArrayList<>();
        for (MonthLine line : months) {
            result.add(new CumulativeLine(line.month(), line.revenue(), line.expense(), line.notes(),
                    cumulativeUpTo(months, line.month())));
        }
        return result;
    }

    /** BR5.1: add the loan amount to the disbursement month's revenue and to the cumulative from that month on. */
    public List<CumulativeLine> withDisbursement(List<MonthLine> months, LocalDate disbursement, BigDecimal loanAmount) {
        for (MonthLine line : months) {
            if (line.expense() == null || (line.revenue() == null && !sameMonth(line.month(), disbursement))) {
                throw new InvalidCashFlowRequestException("revenue and expense are required");
            }
        }
        BigDecimal loan = loanAmount == null ? null : BigDecimal.valueOf(loanAmount.doubleValue());
        List<MonthLine> zeroFilled = new ArrayList<>();
        for (MonthLine line : months) {
            zeroFilled.add(new MonthLine(line.month(), line.revenue() == null ? BigDecimal.ZERO : line.revenue(),
                    line.expense(), line.notes()));
        }
        List<CumulativeLine> result = new ArrayList<>();
        for (MonthLine line : months) {
            boolean same = sameMonth(line.month(), disbursement);
            boolean onOrAfter = same || line.month().isAfter(disbursement);
            if (onOrAfter && loan == null) {
                throw new InvalidCashFlowRequestException("loan amount is required");
            }
            BigDecimal revenue = line.revenue();
            if (same) {
                revenue = revenue == null ? loan : loan.add(revenue);
            }
            BigDecimal cumulative = cumulativeUpTo(zeroFilled, line.month());
            if (onOrAfter) {
                cumulative = cumulative.add(loan);
            }
            result.add(new CumulativeLine(line.month(), revenue, line.expense(), line.notes(), cumulative));
        }
        return result;
    }

    private static boolean sameMonth(LocalDate a, LocalDate b) {
        return a.getYear() == b.getYear() && a.getMonthValue() == b.getMonthValue();
    }
}
