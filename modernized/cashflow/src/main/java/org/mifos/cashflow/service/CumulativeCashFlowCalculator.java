package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.model.CumulativeLine;
import org.mifos.cashflow.model.MonthLine;
import org.springframework.stereotype.Component;

/** 舊 CashFlowDetail.java:53-61 的累計公式：日期≤該月的（收入−支出）之和。 */
@Component
public class CumulativeCashFlowCalculator {

    /** 驗證用累計；呼叫端須確保收入與支出非空。 */
    public BigDecimal cumulativeAt(List<MonthLine> lines, LocalDate month) {
        BigDecimal cumulative = BigDecimal.ZERO;
        for (MonthLine line : lines) {
            if (line.month().compareTo(month) <= 0) {
                cumulative = cumulative.add(line.revenue().subtract(line.expense()));
            }
        }
        return cumulative;
    }

    /** E8：任一月 revenue 或 expense 為空 → 拒絕（舊 NPE）。 */
    public List<CumulativeLine> transform(List<MonthLine> lines) {
        for (MonthLine line : lines) {
            if (line.revenue() == null || line.expense() == null) {
                throw new InvalidCashFlowRequestException("revenue and expense are required for cumulative cash flow");
            }
        }
        List<CumulativeLine> result = new ArrayList<>();
        for (MonthLine line : lines) {
            result.add(new CumulativeLine(line.month(), line.revenue(), line.expense(), line.notes(),
                    cumulativeAt(lines, line.month())));
        }
        return result;
    }

    /** E7：舊 CashFlowController.java:83-113；撥款月 revenue 為空當 0（刻意變更 C4）。 */
    public List<CumulativeLine> withDisbursement(List<MonthLine> lines, LocalDate disbursement, BigDecimal loanAmount) {
        YearMonth disb = YearMonth.from(disbursement);
        BigDecimal loan = loanAmount == null ? null : BigDecimal.valueOf(loanAmount.doubleValue());
        for (MonthLine line : lines) {
            YearMonth ym = YearMonth.from(line.month());
            if (line.expense() == null || (line.revenue() == null && !ym.equals(disb))) {
                throw new InvalidCashFlowRequestException("revenue and expense are required for cumulative cash flow");
            }
            if (loan == null && !ym.isBefore(disb)) {
                throw new InvalidCashFlowRequestException("loanAmount is required");
            }
        }
        List<CumulativeLine> result = new ArrayList<>();
        for (MonthLine line : lines) {
            YearMonth ym = YearMonth.from(line.month());
            BigDecimal revenue = line.revenue();
            if (ym.equals(disb)) {
                revenue = loan.add(revenue == null ? BigDecimal.ZERO : revenue);
            }
            BigDecimal cumulative = BigDecimal.ZERO;
            for (MonthLine other : lines) {
                if (other.month().compareTo(line.month()) <= 0) {
                    BigDecimal rev = other.revenue() == null ? BigDecimal.ZERO : other.revenue();
                    cumulative = cumulative.add(rev.subtract(other.expense()));
                }
            }
            if (!ym.isBefore(disb)) {
                cumulative = cumulative.add(loan);
            }
            result.add(new CumulativeLine(line.month(), revenue, line.expense(), line.notes(), cumulative));
        }
        return result;
    }
}
