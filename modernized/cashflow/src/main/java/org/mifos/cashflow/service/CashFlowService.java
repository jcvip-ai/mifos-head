package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.domain.MonthlyCashFlow;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowConstants;
import org.mifos.cashflow.model.MonthLine;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Legacy CashFlowServiceImpl: boundary, month generation and save. */
@Service
public class CashFlowService {

    private final CashFlowRepository repository;
    private final CashFlowProperties properties;

    public CashFlowService(CashFlowRepository repository, CashFlowProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public CashFlowBoundary getBoundary(LocalDate firstInstallment, LocalDate lastInstallment) {
        try {
            LocalDate start = firstInstallment.minusMonths(CashFlowConstants.MONTHS_BEFORE).withDayOfMonth(1);
            LocalDate end = lastInstallment.plusMonths(CashFlowConstants.MONTHS_AFTER).withDayOfMonth(1);
            int months = (int) ChronoUnit.MONTHS.between(start, end) + 1;
            return new CashFlowBoundary(start.getMonthValue(), start.getYear(), months);
        } catch (DateTimeException e) {
            throw new InvalidCashFlowRequestException("date out of range", e);
        }
    }

    /** Months i = 0.. while i &lt; numberOfMonths; the count is checked against the limit before expanding. */
    public List<MonthLine> monthsFor(int startYear, int startMonth, BigDecimal numberOfMonths) {
        LocalDate first;
        try {
            first = LocalDate.of(startYear, startMonth, 1);
        } catch (DateTimeException e) {
            throw new InvalidCashFlowRequestException("start year/month out of range", e);
        }
        BigDecimal ceil = numberOfMonths.signum() <= 0 ? BigDecimal.ZERO : numberOfMonths.setScale(0, RoundingMode.CEILING);
        if (ceil.compareTo(BigDecimal.valueOf(properties.getMaxMonths())) > 0) {
            throw new InvalidCashFlowRequestException("too many months: " + ceil);
        }
        int count = ceil.intValueExact();
        List<MonthLine> result = new ArrayList<>();
        try {
            for (int i = 0; i < count; i++) {
                result.add(new MonthLine(first.plusMonths(i), null, null, null));
            }
        } catch (DateTimeException e) {
            throw new InvalidCashFlowRequestException("month out of range", e);
        }
        return result;
    }

    @Transactional
    public Integer save(List<MonthLine> months, BigDecimal totalCapital, BigDecimal totalLiability) {
        CashFlow cashFlow = new CashFlow();
        if (months != null && !months.isEmpty()) {
            cashFlow.setCapital(totalCapital);
            cashFlow.setLiability(totalLiability);
            for (MonthLine line : months) {
                if (line == null || line.month() == null) {
                    throw new InvalidCashFlowRequestException("monthly cash flow element is null or has no month");
                }
                cashFlow.getMonthlyCashFlowDetails()
                        .add(new MonthlyCashFlow(line.month(), line.revenue(), line.expense(), line.notes()));
            }
        }
        return repository.save(cashFlow).getId();
    }
}
