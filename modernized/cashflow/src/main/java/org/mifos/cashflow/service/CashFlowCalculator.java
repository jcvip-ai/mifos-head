package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.model.CashFlowInput;
import org.mifos.cashflow.model.CashFlowTotals;
import org.mifos.cashflow.model.CumulativeMonth;
import org.mifos.cashflow.model.InvalidRequestException;
import org.mifos.cashflow.model.MonthlyCashFlowItem;
import org.springframework.stereotype.Component;

@Component
public class CashFlowCalculator {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public CashFlowTotals computeTotals(CashFlowInput form) {
        BigDecimal expenses = BigDecimal.ZERO;
        BigDecimal revenues = BigDecimal.ZERO;
        if (form.months() != null) {
            for (MonthlyCashFlowItem m : form.months()) {
                expenses = expenses.add(m.expense());
                revenues = revenues.add(m.revenue());
            }
        }
        return new CashFlowTotals(expenses, revenues);
    }

    public BigDecimal cumulativeCashFlow(List<MonthlyCashFlowItem> months, LocalDate upTo) {
        BigDecimal sum = BigDecimal.ZERO;
        for (MonthlyCashFlowItem m : months) {
            if (!m.month().isAfter(upTo)) {
                if (m.revenue() == null || m.expense() == null) {
                    throw new InvalidRequestException("null revenue or expense");
                }
                sum = sum.add(m.revenue().subtract(m.expense()));
            }
        }
        return sum;
    }

    public BigDecimal indebtednessRate(BigDecimal liab, BigDecimal loan, BigDecimal capital) {
        return liab.add(loan).multiply(HUNDRED).divide(capital, 2, RoundingMode.HALF_EVEN);
    }

    public BigDecimal repaymentCapacity(BigDecimal rev, BigDecimal exp, BigDecimal loan, BigDecimal installmentTotal) {
        if (rev == null || exp == null || loan == null || installmentTotal == null
                || installmentTotal.signum() == 0) {
            throw new InvalidRequestException("invalid repayment capacity input");
        }
        return rev.subtract(exp).add(loan).multiply(HUNDRED).divide(installmentTotal, 2, RoundingMode.HALF_UP);
    }

    public List<CumulativeMonth> adjustForDisbursement(LocalDate d, BigDecimal loan, List<MonthlyCashFlowItem> m) {
        List<MonthlyCashFlowItem> months = m == null ? List.of() : m;
        YearMonth disb = YearMonth.from(d);
        List<MonthlyCashFlowItem> normalized = new ArrayList<>();
        for (MonthlyCashFlowItem item : months) {
            YearMonth ym = YearMonth.from(item.month());
            if (item.expense() == null || (item.revenue() == null && !ym.equals(disb))) {
                throw new InvalidRequestException("null revenue or expense");
            }
            if (loan == null && !ym.isBefore(disb)) {
                throw new InvalidRequestException("loanAmount required");
            }
            BigDecimal revenue = item.revenue() == null ? BigDecimal.ZERO : item.revenue();
            normalized.add(new MonthlyCashFlowItem(item.month(), revenue, item.expense(), item.notes()));
        }
        List<CumulativeMonth> result = new ArrayList<>();
        for (MonthlyCashFlowItem item : normalized) {
            YearMonth ym = YearMonth.from(item.month());
            BigDecimal cumulative = cumulativeCashFlow(normalized, item.month());
            BigDecimal revenue = item.revenue();
            if (ym.equals(disb)) {
                revenue = loan.add(revenue);
            }
            if (!ym.isBefore(disb)) {
                cumulative = cumulative.add(loan);
            }
            result.add(new CumulativeMonth(item.month(), revenue, item.expense(), item.notes(), cumulative));
        }
        return result;
    }

    public List<CumulativeMonth> toLoanAccountCashFlow(List<MonthlyCashFlowItem> m) {
        List<MonthlyCashFlowItem> months = m == null ? List.of() : m;
        for (MonthlyCashFlowItem item : months) {
            if (item.revenue() == null || item.expense() == null) {
                throw new InvalidRequestException("null revenue or expense");
            }
        }
        List<CumulativeMonth> result = new ArrayList<>();
        for (MonthlyCashFlowItem item : months) {
            result.add(new CumulativeMonth(item.month(), item.revenue(), item.expense(), item.notes(),
                    cumulativeCashFlow(months, item.month())));
        }
        return result;
    }
}
