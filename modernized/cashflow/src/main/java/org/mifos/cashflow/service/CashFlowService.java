package org.mifos.cashflow.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.domain.MonthlyCashFlow;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowDetail;
import org.mifos.cashflow.model.MonthlyCashFlowDetail;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CashFlowService {

    private static final int EXTRA_MONTHS = 1;

    private final CashFlowRepository repository;

    public CashFlowService(CashFlowRepository repository) {
        this.repository = repository;
    }

    public CashFlowBoundary boundary(LocalDate first, LocalDate last) {
        LocalDate start = first.minusMonths(EXTRA_MONTHS).withDayOfMonth(1);
        LocalDate end = last.plusMonths(EXTRA_MONTHS).withDayOfMonth(1);
        int months = (int) ChronoUnit.MONTHS.between(start, end) + 1;
        return new CashFlowBoundary(start.getMonthValue(), start.getYear(), months);
    }

    public List<MonthlyCashFlowDetail> cashFlowFor(int startYear, int startMonth, double numberOfMonths) {
        LocalDateTime current = LocalDateTime.of(startYear, startMonth, 1, 1, 1, 1, 1_000_000);
        List<MonthlyCashFlowDetail> result = new ArrayList<>();
        for (int i = 0; i < numberOfMonths; i++) {
            result.add(new MonthlyCashFlowDetail(current, null, null, null));
            current = current.plusMonths(1);
        }
        return result;
    }

    public Integer save(CashFlowDetail detail) {
        CashFlow cashFlow = new CashFlow();
        for (MonthlyCashFlowDetail month : detail.monthlyCashFlows()) {
            cashFlow.getMonthlyCashFlows().add(new MonthlyCashFlow(month.dateTime().toLocalDate(), month.revenue(),
                    month.expense(), month.notes()));
            cashFlow.setCapital(detail.totalCapital());
            cashFlow.setLiability(detail.totalLiability());
        }
        return repository.save(cashFlow).getId();
    }
}
