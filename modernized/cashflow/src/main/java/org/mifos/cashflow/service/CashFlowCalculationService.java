package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowData;
import org.mifos.cashflow.model.CashFlowFormData;
import org.mifos.cashflow.model.MonthlyDetail;
import org.mifos.cashflow.model.MonthlyEntry;
import org.mifos.cashflow.model.TransformResult;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.stereotype.Service;

/** Legacy: cashflow/.../service/CashFlowServiceImpl.java and ui/controller/CashFlowController.java. */
@Service
public class CashFlowCalculationService {

    private static final int EXTRA_MONTHS = 1;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final CashFlowProperties properties;

    public CashFlowCalculationService(CashFlowProperties properties) {
        this.properties = properties;
    }

    /** BR1.3, SVC:67-74 */
    public CashFlowBoundary boundary(LocalDate firstDueDate, LocalDate lastDueDate) {
        LocalDate start = firstDueDate.minusMonths(EXTRA_MONTHS).withDayOfMonth(1);
        LocalDate end = lastDueDate.plusMonths(EXTRA_MONTHS).withDayOfMonth(1);
        int months = (int) ChronoUnit.MONTHS.between(start, end) + 1;
        return new CashFlowBoundary(start.getMonthValue(), start.getYear(), months);
    }

    /** BR1.1, BR1.2, SVC:52-64 */
    public CashFlowData monthsFor(int startYear, int startMonth, double numberOfMonths) {
        if (Math.ceil(numberOfMonths) > properties.getMaxMonths()) {
            throw new ValidationFailedException(List.of(ValidationError.of(ValidationError.MAX_MONTHS, properties.getMaxMonths())));
        }
        List<MonthlyEntry> months = new ArrayList<>();
        LocalDate current = LocalDate.of(startYear, startMonth, 1);
        for (int i = 0; i < numberOfMonths; i++) {
            months.add(new MonthlyEntry(current, null, null, null));
            current = current.plusMonths(1);
        }
        return new CashFlowData(null, null, months);
    }

    /** BR2.1, CTRL:66-72 */
    public CashFlowFormData formFromDates(LocalDate first, LocalDate last, boolean capture, Double loan, Double ratio) {
        CashFlowBoundary b = boundary(first, last);
        return new CashFlowFormData(capture, loan, ratio, monthsFor(b.startYear(), b.startMonth(), b.numberOfMonths()));
    }

    /** BR2.2, CTRL:116-120 */
    public CashFlowFormData prepareForm(int startYear, int startMonth, int noOfMonths, boolean capture, Double loan,
                                        Double ratio) {
        return new CashFlowFormData(capture, loan, ratio, monthsFor(startYear, startMonth, noOfMonths));
    }

    /** BR10.1, BR10.2, CTRL:75-113 */
    public List<MonthlyDetail> adjustForDisbursement(CashFlowData data, LocalDate disbursementDate, Double loanAmount) {
        YearMonth disbursement = YearMonth.from(disbursementDate);
        if (loanAmount == null && data.monthlyCashFlows().stream()
                .anyMatch(e -> !YearMonth.from(e.monthDate()).isBefore(disbursement))) {
            throw new InvalidRequestException("loanAmount is required");
        }
        List<MonthlyDetail> result = new ArrayList<>();
        for (MonthlyEntry e : data.monthlyCashFlows()) {
            YearMonth month = YearMonth.from(e.monthDate());
            BigDecimal revenue = e.revenue();
            BigDecimal cumulative = data.cumulativeAt(e.monthDate());
            if (month.equals(disbursement)) {
                revenue = BigDecimal.valueOf(loanAmount).add(revenue);
            }
            if (!month.isBefore(disbursement)) {
                cumulative = cumulative.add(BigDecimal.valueOf(loanAmount));
            }
            result.add(new MonthlyDetail(e.monthDate(), cumulative, e.notes(), revenue, e.expense()));
        }
        return result;
    }

    /** BR10.3, CTRL:50-64 */
    public TransformResult transform(CashFlowData data) {
        List<MonthlyDetail> months = new ArrayList<>();
        for (MonthlyEntry e : data.monthlyCashFlows()) {
            months.add(new MonthlyDetail(e.monthDate(), data.cumulativeAt(e.monthDate()), e.notes(), e.revenue(), e.expense()));
        }
        return new TransformResult(months, data.totalCapital(), data.totalLiability());
    }

    /** BR9.1, BR9.2, FORM:134-141 */
    public BigDecimal repaymentCapacity(BigDecimal totalRevenues, BigDecimal totalExpenses, BigDecimal loanAmount,
                                        BigDecimal totalInstallmentAmount) {
        if (totalInstallmentAmount.signum() == 0) {
            throw new InvalidRequestException("totalInstallmentAmount must not be zero");
        }
        return totalRevenues.subtract(totalExpenses).add(loanAmount).multiply(HUNDRED)
                .divide(totalInstallmentAmount, 2, RoundingMode.HALF_UP);
    }
}
