package org.mifos.cashflow.service;

import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.domain.MonthlyCashFlow;
import org.mifos.cashflow.model.CashFlowData;
import org.mifos.cashflow.model.MonthlyEntry;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Legacy: CashFlowServiceImpl.java:47-49,76-90 (capital and liability only stored when months exist). */
@Service
public class CashFlowStorageService {

    private static final int MAX_NOTES = 300;

    private final CashFlowRepository repository;

    public CashFlowStorageService(CashFlowRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Integer save(CashFlowData data) {
        boolean hasMonths = !data.monthlyCashFlows().isEmpty();
        CashFlow cashFlow = new CashFlow(hasMonths ? data.totalCapital() : null, hasMonths ? data.totalLiability() : null);
        for (MonthlyEntry e : data.monthlyCashFlows()) {
            if (e.notes() != null && e.notes().length() > MAX_NOTES) {
                throw new InvalidRequestException("notes longer than " + MAX_NOTES + " characters");
            }
            cashFlow.add(new MonthlyCashFlow(e.monthDate(), e.revenue(), e.expense(), e.notes()));
        }
        return repository.save(cashFlow).getId();
    }

    @Transactional(readOnly = true)
    public CashFlowData load(Integer id) {
        CashFlow cashFlow = repository.findById(id).orElseThrow(() -> new CashFlowNotFoundException(id));
        List<MonthlyEntry> months = new ArrayList<>();
        for (MonthlyCashFlow m : cashFlow.getMonthlyCashFlows()) {
            months.add(new MonthlyEntry(m.getMonthYear(), m.getRevenue(), m.getExpenses(), m.getNotes()));
        }
        return new CashFlowData(cashFlow.getCapital(), cashFlow.getLiability(), months);
    }
}
