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

/** 舊 CashFlowDetail／CashFlowForm／CashFlowController 的計算部分。 */
@Component
public class CashFlowCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** 舊 CashFlowValidator.setTotalsOnCashFlowForm（VAL:66-76）。 */
    public CashFlowTotals computeTotals(CashFlowInput form) {
        BigDecimal expenses = BigDecimal.ZERO;
        BigDecimal revenues = BigDecimal.ZERO;
        if (form.months() != null) {
            for (MonthlyCashFlowItem m : form.months()) {
                expenses = expenses.add(required(m.expense()));
                revenues = revenues.add(required(m.revenue()));
            }
        }
        return new CashFlowTotals(expenses, revenues);
    }

    /** 舊 CashFlowDetail.getCumulativeCashFlowForMonth（CFD:53-61），以 LocalDate 比較。 */
    public BigDecimal cumulativeCashFlow(List<MonthlyCashFlowItem> months, LocalDate upTo) {
        BigDecimal cumulative = BigDecimal.ZERO;
        for (MonthlyCashFlowItem m : months) {
            if (!m.month().isAfter(upTo)) {
                cumulative = cumulative.add(required(m.revenue()).subtract(required(m.expense())));
            }
        }
        return cumulative;
    }

    /** 舊 CashFlowValidator.validateIndebtednessRatio（VAL:91-92）：scale 2、HALF_EVEN。 */
    public BigDecimal indebtednessRate(BigDecimal liab, BigDecimal loan, BigDecimal capital) {
        return liab.add(loan).multiply(HUNDRED).divide(capital, 2, RoundingMode.HALF_EVEN);
    }

    /** 舊 CashFlowForm.computeRepaymentCapacity（FORM:134-141）：scale 2、HALF_UP。 */
    public BigDecimal repaymentCapacity(BigDecimal rev, BigDecimal exp, BigDecimal loan, BigDecimal installmentTotal) {
        if (rev == null || exp == null || loan == null || installmentTotal == null
                || installmentTotal.compareTo(BigDecimal.ZERO) == 0) {
            throw new InvalidRequestException("invalid repayment capacity input");
        }
        return rev.subtract(exp).add(loan).multiply(HUNDRED).divide(installmentTotal, 2, RoundingMode.HALF_UP);
    }

    /** 舊 CashFlowController.retrieveMonthlyCashflowDetails（CTL:75-113）。 */
    public List<CumulativeMonth> adjustForDisbursement(LocalDate d, BigDecimal loan, List<MonthlyCashFlowItem> m) {
        List<MonthlyCashFlowItem> months = m == null ? List.of() : m;
        YearMonth disbursement = YearMonth.from(d);
        boolean needsLoan = months.stream().anyMatch(i -> !YearMonth.from(i.month()).isBefore(disbursement));
        if (needsLoan && loan == null) {
            throw new InvalidRequestException("loanAmount is required");
        }
        // 撥款月的 revenue 為 null 時當 0（CHG-3），其餘 null 由 cumulativeCashFlow 拒絕。
        List<MonthlyCashFlowItem> normalized = new ArrayList<>();
        for (MonthlyCashFlowItem i : months) {
            boolean sameMonth = YearMonth.from(i.month()).equals(disbursement);
            normalized.add(sameMonth && i.revenue() == null
                    ? new MonthlyCashFlowItem(i.month(), BigDecimal.ZERO, i.expense(), i.notes()) : i);
        }
        List<CumulativeMonth> result = new ArrayList<>();
        for (MonthlyCashFlowItem n : normalized) {
            YearMonth ym = YearMonth.from(n.month());
            BigDecimal cumulative = cumulativeCashFlow(normalized, n.month());
            BigDecimal revenue = n.revenue();
            if (ym.equals(disbursement)) {
                revenue = loan.add(n.revenue());
            }
            if (!ym.isBefore(disbursement)) {
                cumulative = cumulative.add(loan);
            }
            result.add(new CumulativeMonth(n.month(), required(revenue), required(n.expense()), n.notes(), cumulative));
        }
        return result;
    }

    /** 舊 CashFlowController.transformCashFlow（CTL:50-64），使用未調整的值。 */
    public List<CumulativeMonth> toLoanAccountCashFlow(List<MonthlyCashFlowItem> m) {
        List<MonthlyCashFlowItem> months = m == null ? List.of() : m;
        List<CumulativeMonth> result = new ArrayList<>();
        for (MonthlyCashFlowItem i : months) {
            result.add(new CumulativeMonth(i.month(), i.revenue(), i.expense(), i.notes(),
                    cumulativeCashFlow(months, i.month())));
        }
        return result;
    }

    private static BigDecimal required(BigDecimal value) {
        if (value == null) {
            throw new InvalidRequestException("revenue and expense are required");
        }
        return value;
    }
}
