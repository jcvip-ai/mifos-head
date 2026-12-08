package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.domain.MonthlyCashFlow;
import org.mifos.cashflow.model.AdjustedMonthlyCashFlow;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.LoanAccountCashFlow;
import org.mifos.cashflow.model.MonthlyCashFlowForm;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CashFlowService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int NOTES_LIMIT = 300;
    private static final int MAX_INTEGER_DIGITS = 17;
    private static final int MAX_SCALE = 4;

    private final CashFlowProperties properties;
    private final CashFlowRepository repository;

    public CashFlowService(CashFlowProperties properties, CashFlowRepository repository) {
        this.properties = properties;
        this.repository = repository;
    }

    /** BR1.2：CashFlowServiceImpl.java:67-74。 */
    public CashFlowBoundary boundaries(LocalDate first, LocalDate last) {
        LocalDate before = first.minusMonths(properties.getMonthsBeforeFirst()).withDayOfMonth(1);
        LocalDate after = last.plusMonths(properties.getMonthsAfterLast()).withDayOfMonth(1);
        long months = ChronoUnit.MONTHS.between(before, after) + 1;
        checkMonthCount(months);
        return new CashFlowBoundary(before.getMonthValue(), before.getYear(), (int) months);
    }

    /** BR1.1：CashFlowServiceImpl.java:52-64（i &lt; numberOfMonths，double 比較）。 */
    public List<MonthlyCashFlowForm> cashFlowFor(int startYear, int startMonth, double numberOfMonths) {
        checkStartMonth(startMonth);
        checkMonthCount(numberOfMonths);
        LocalDate start = LocalDate.of(startYear, startMonth, 1);
        List<MonthlyCashFlowForm> months = new ArrayList<>();
        for (int i = 0; i < numberOfMonths; i++) {
            months.add(new MonthlyCashFlowForm(start.plusMonths(i), null, null, null));
        }
        return months;
    }

    public CashFlowForm formByDueDates(LocalDate first, LocalDate last, Boolean flag, BigDecimal loan, BigDecimal ratio) {
        CashFlowBoundary b = boundaries(first, last);
        return new CashFlowForm(cashFlowFor(b.startYear(), b.startMonth(), b.numberOfMonths()),
                Boolean.TRUE.equals(flag), loan, ratio, null, null);
    }

    public CashFlowForm formByPeriod(int year, int month, double n, BigDecimal loan, BigDecimal ratio, Boolean flag) {
        return new CashFlowForm(cashFlowFor(year, month, n), Boolean.TRUE.equals(flag), loan, ratio, null, null);
    }

    /** BR3.2：HALF_UP，與負債比的 HALF_EVEN 分開。 */
    public BigDecimal repaymentCapacity(BigDecimal revenues, BigDecimal expenses, BigDecimal loan, BigDecimal installment) {
        if (revenues == null || expenses == null || loan == null || installment == null
                || installment.signum() == 0) {
            throw new BadRequestException("totalRevenues, totalExpenses, loanAmount are required and totalInstallmentAmount must not be 0");
        }
        return revenues.subtract(expenses).add(loan).multiply(HUNDRED)
                .divide(installment, properties.getRepayment().getScale(), properties.getRepayment().getRounding());
    }

    public List<AdjustedMonthlyCashFlow> adjustForDisbursement(CashFlowForm form, LocalDate disbursement) {
        YearMonth disbursementMonth = YearMonth.from(disbursement);
        checkDisbursementInput(form, disbursementMonth);
        CashFlowForm working = withDisbursementRevenueDefaulted(form, disbursement);
        BigDecimal loan = form.loanAmount();
        List<AdjustedMonthlyCashFlow> result = new ArrayList<>();
        for (MonthlyCashFlowForm m : working.getMonthlyCashFlows()) {
            YearMonth ym = YearMonth.from(m.month());
            BigDecimal revenue = m.revenue();
            BigDecimal cumulative = working.cumulativeCashFlow(m.month());
            if (ym.equals(disbursementMonth)) {
                revenue = loan.add(revenue);
            }
            if (!ym.isBefore(disbursementMonth)) {
                cumulative = cumulative.add(loan);
            }
            result.add(new AdjustedMonthlyCashFlow(m.month(), cumulative, m.notes(), revenue, m.expense()));
        }
        return result;
    }

    /** 撥款月的空值 revenue 代換為 0，只改工作副本（BR3.3）。 */
    CashFlowForm withDisbursementRevenueDefaulted(CashFlowForm form, LocalDate disbursement) {
        YearMonth disbursementMonth = YearMonth.from(disbursement);
        List<MonthlyCashFlowForm> copy = new ArrayList<>();
        for (MonthlyCashFlowForm m : form.getMonthlyCashFlows()) {
            boolean hit = YearMonth.from(m.month()).equals(disbursementMonth) && m.revenue() == null;
            copy.add(hit ? new MonthlyCashFlowForm(m.month(), BigDecimal.ZERO, m.expense(), m.notes()) : m);
        }
        return new CashFlowForm(copy, form.captureCapitalLiabilityInfo(), form.loanAmount(),
                form.indebtednessRatio(), form.getTotalCapital(), form.getTotalLiability());
    }

    private void checkDisbursementInput(CashFlowForm form, YearMonth disbursementMonth) {
        for (MonthlyCashFlowForm m : form.getMonthlyCashFlows()) {
            YearMonth ym = YearMonth.from(m.month());
            if (m.expense() == null) {
                throw new BadRequestException("expense is required for " + m.month());
            }
            if (m.revenue() == null && !ym.equals(disbursementMonth)) {
                throw new BadRequestException("revenue is required for " + m.month());
            }
            if (form.loanAmount() == null && !ym.isBefore(disbursementMonth)) {
                throw new BadRequestException("loanAmount is required");
            }
        }
    }

    public LoanAccountCashFlow toLoanAccountCashFlow(CashFlowForm form) {
        List<AdjustedMonthlyCashFlow> months = new ArrayList<>();
        for (MonthlyCashFlowForm m : form.getMonthlyCashFlows()) {
            if (m.revenue() == null || m.expense() == null) {
                throw new BadRequestException("revenue and expense are required for " + m.month());
            }
        }
        for (MonthlyCashFlowForm m : form.getMonthlyCashFlows()) {
            months.add(new AdjustedMonthlyCashFlow(m.month(), form.cumulativeCashFlow(m.month()), m.notes(),
                    m.revenue(), m.expense()));
        }
        return new LoanAccountCashFlow(months, form.getTotalCapital(), form.getTotalLiability());
    }

    /** BR6.1：capital、liability 只在逐月迴圈內複製（CashFlowServiceImpl.java:76-89）。 */
    @Transactional
    public Integer save(List<MonthlyCashFlowForm> months, BigDecimal capital, BigDecimal liability) {
        checkStorable(months, capital, liability);
        CashFlow cashFlow = new CashFlow();
        for (MonthlyCashFlowForm m : months) {
            cashFlow.getMonthlyCashFlows().add(new MonthlyCashFlow(m.month(), m.revenue(), m.expense(), m.notes()));
            cashFlow.setCapital(capital);
            cashFlow.setLiability(liability);
        }
        return repository.save(cashFlow).getId();
    }

    private void checkStorable(List<MonthlyCashFlowForm> months, BigDecimal capital, BigDecimal liability) {
        checkAmount(capital);
        checkAmount(liability);
        for (MonthlyCashFlowForm m : months) {
            if (m.notes() != null && m.notes().length() > NOTES_LIMIT) {
                throw new BadRequestException("notes must not exceed " + NOTES_LIMIT + " characters");
            }
            checkAmount(m.revenue());
            checkAmount(m.expense());
        }
    }

    private void checkAmount(BigDecimal value) {
        if (value == null) {
            return;
        }
        BigDecimal v = value.stripTrailingZeros();
        int scale = Math.max(v.scale(), 0);
        if (scale > MAX_SCALE || v.precision() - v.scale() > MAX_INTEGER_DIGITS) {
            throw new BadRequestException("amount exceeds storable precision");
        }
    }

    private void checkMonthCount(double n) {
        if (n > properties.getMaxMonths()) {
            throw new BadRequestException("number of months must not exceed " + properties.getMaxMonths());
        }
    }

    private void checkStartMonth(int m) {
        if (m < 1 || m > 12) {
            throw new BadRequestException("startMonth must be between 1 and 12");
        }
    }
}
