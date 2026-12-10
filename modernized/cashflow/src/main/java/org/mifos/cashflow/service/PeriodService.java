package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowInput;
import org.mifos.cashflow.model.InvalidRequestException;
import org.mifos.cashflow.model.MonthlyCashFlowItem;
import org.springframework.stereotype.Service;

/** 舊 CashFlowServiceImpl.cashFlowFor／cashFlowBoundaries（SVC:52-74）與 CashFlowController 建表單（CTL:66-72,115-120）。 */
@Service
public class PeriodService {

    /** 邊界前後各延伸 1 個月（舊 CashFlowConstants.java:45）。 */
    private static final int EXTRA_MONTHS = 1;

    private final CashFlowProperties properties;

    public PeriodService(CashFlowProperties properties) {
        this.properties = properties;
    }

    public List<MonthlyCashFlowItem> cashFlowFor(int startYear, int startMonth, double numberOfMonths) {
        if (startMonth < 1 || startMonth > 12) {
            throw new InvalidRequestException("startMonth must be 1..12");
        }
        double count = numberOfMonths > 0 ? Math.ceil(numberOfMonths) : 0;
        if (count > properties.maxMonths()) {
            throw new InvalidRequestException("too many months");
        }
        LocalDate start = LocalDate.of(startYear, startMonth, 1);
        List<MonthlyCashFlowItem> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            result.add(new MonthlyCashFlowItem(start.plusMonths(i), null, null, null));
        }
        return result;
    }

    public CashFlowBoundary boundaries(LocalDate firstDue, LocalDate lastDue) {
        LocalDate start = firstDue.minusMonths(EXTRA_MONTHS);
        LocalDate end = lastDue.plusMonths(EXTRA_MONTHS);
        long months = (end.getYear() - (long) start.getYear()) * 12 + (end.getMonthValue() - start.getMonthValue()) + 1;
        return new CashFlowBoundary(start.getMonthValue(), start.getYear(), months);
    }

    public CashFlowInput formByMonths(int startYear, int startMonth, double numberOfMonths, boolean flag,
                                      BigDecimal loanAmount, Double indebtednessRatio) {
        return new CashFlowInput(flag, loanAmount, indebtednessRatio, null, null,
                cashFlowFor(startYear, startMonth, numberOfMonths));
    }

    public CashFlowInput formByDueDates(LocalDate firstDue, LocalDate lastDue, boolean flag,
                                        BigDecimal loanAmount, Double indebtednessRatio) {
        CashFlowBoundary b = boundaries(firstDue, lastDue);
        return new CashFlowInput(flag, loanAmount, indebtednessRatio, null, null,
                cashFlowFor(b.startYear(), b.startMonth(), b.numberOfMonths()));
    }
}
