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

/** 舊 CashFlowServiceImpl.java:46-88：邊界、月份展開、儲存。 */
@Service
public class CashFlowService {
    private final CashFlowRepository repository;
    private final CashFlowProperties properties;

    public CashFlowService(CashFlowRepository repository, CashFlowProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    /** 舊 CashFlowServiceImpl.java:68-73。 */
    public CashFlowBoundary boundary(LocalDate first, LocalDate last) {
        try {
            LocalDate start = first.minusMonths(CashFlowConstants.MONTHS_BEFORE_FIRST).withDayOfMonth(1);
            LocalDate end = last.plusMonths(CashFlowConstants.MONTHS_AFTER_LAST).withDayOfMonth(1);
            long months = ChronoUnit.MONTHS.between(start, end) + 1;
            return new CashFlowBoundary(start.getMonthValue(), start.getYear(), Math.toIntExact(months));
        } catch (DateTimeException | ArithmeticException e) {
            throw new InvalidCashFlowRequestException("date out of range", e);
        }
    }

    /** 舊 CashFlowServiceImpl.java:52-59：筆數＝滿足 i＜n 的非負整數 i 個數；先算筆數再檢查上限。 */
    public List<MonthLine> months(int startYear, int startMonth, BigDecimal numberOfMonths) {
        if (startMonth < 1 || startMonth > 12) {
            throw new InvalidCashFlowRequestException("startMonth must be 1-12");
        }
        BigDecimal count = numberOfMonths.signum() <= 0 ? BigDecimal.ZERO
                : numberOfMonths.setScale(0, RoundingMode.CEILING);
        if (count.compareTo(BigDecimal.valueOf(properties.maxMonths())) > 0) {
            throw new InvalidCashFlowRequestException("too many months (max " + properties.maxMonths() + ")");
        }
        try {
            LocalDate first = LocalDate.of(startYear, startMonth, 1);
            List<MonthLine> lines = new ArrayList<>();
            for (int i = 0; i < count.intValue(); i++) {
                lines.add(new MonthLine(first.plusMonths(i), null, null, null));
            }
            return lines;
        } catch (DateTimeException e) {
            throw new InvalidCashFlowRequestException("date out of range", e);
        }
    }

    /** 舊 CashFlowServiceImpl.java:76-84：只在至少一個月份時寫入總資本與總負債（舊缺陷保留）。 */
    @Transactional
    public Integer save(BigDecimal totalCapital, BigDecimal totalLiability, List<MonthLine> months) {
        CashFlow cashFlow = new CashFlow();
        if (months != null) {
            for (MonthLine line : months) {
                if (line == null || line.month() == null) {
                    throw new InvalidCashFlowRequestException("monthly cash flow element requires month");
                }
                cashFlow.add(new MonthlyCashFlow(line.month(), line.revenue(), line.expense(), line.notes()));
                cashFlow.setCapital(totalCapital);
                cashFlow.setLiability(totalLiability);
            }
        }
        return repository.save(cashFlow).getId();
    }
}
