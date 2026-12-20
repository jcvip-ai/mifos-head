package org.mifos.cashflow.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.dto.CashFlowBoundary;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;
import org.mifos.cashflow.web.InvalidRequestException;
import org.springframework.stereotype.Service;

@Service
public class CashFlowPeriodService {

    private final CashFlowProperties properties;

    public CashFlowPeriodService(CashFlowProperties properties) {
        this.properties = properties;
    }

    public CashFlowBoundary getCashFlowBoundary(LocalDate firstInstallmentDueDate, LocalDate lastInstallmentDueDate) {
        YearMonth start = YearMonth.from(firstInstallmentDueDate).minusMonths(properties.extensionMonths());
        YearMonth end = YearMonth.from(lastInstallmentDueDate).plusMonths(properties.extensionMonths());
        int numberOfMonths = (int) ChronoUnit.MONTHS.between(start, end) + 1;
        return new CashFlowBoundary(start.getMonthValue(), start.getYear(), numberOfMonths);
    }

    public List<MonthlyCashFlowItem> cashFlowFor(int startYear, int startMonth, double numberOfMonths) {
        if (startMonth < 1 || startMonth > 12) {
            throw new InvalidRequestException("startMonth", "startMonth must be between 1 and 12");
        }
        LocalDateTime current = LocalDateTime.of(startYear, startMonth, 1, 1, 1, 1, 1_000_000);
        List<MonthlyCashFlowItem> rows = new ArrayList<>();
        for (int i = 0; i < numberOfMonths; i++) {
            rows.add(new MonthlyCashFlowItem(current, null, null, null, null));
            current = current.plusMonths(1);
        }
        return rows;
    }
}
