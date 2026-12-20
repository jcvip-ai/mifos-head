package org.mifos.cashflow.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.domain.MonthlyCashFlow;
import org.mifos.cashflow.dto.CashFlowRequests.SaveRequest;
import org.mifos.cashflow.dto.CashFlowResponses.CashFlowResponse;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.mifos.cashflow.web.InvalidRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CashFlowStorageService {

    private final CashFlowRepository repository;

    public CashFlowStorageService(CashFlowRepository repository) {
        this.repository = repository;
    }

    /** No validation (legacy BR-CF-007). Totals are only set when there is at least one month (legacy defect kept). */
    @Transactional
    public Long save(SaveRequest request) {
        CashFlow cashFlow = new CashFlow();
        List<MonthlyCashFlowItem> items = request.monthlyCashFlows() == null ? List.of() : request.monthlyCashFlows();
        for (int i = 0; i < items.size(); i++) {
            MonthlyCashFlowItem item = items.get(i);
            if (item == null || item.dateTime() == null) {
                throw new InvalidRequestException("monthlyCashFlows[" + i + "].dateTime", "dateTime is required");
            }
            cashFlow.add(new MonthlyCashFlow(item.dateTime().toLocalDate(), item.revenue(), item.expenses(), item.notes()));
            cashFlow.setTotalCapital(request.totalCapital());
            cashFlow.setTotalLiability(request.totalLiability());
        }
        return repository.save(cashFlow).getId();
    }

    @Transactional(readOnly = true)
    public Optional<CashFlowResponse> find(Long id) {
        return repository.findById(id).map(cf -> {
            List<MonthlyCashFlowItem> items = new ArrayList<>();
            for (MonthlyCashFlow m : cf.getMonthlyCashFlows()) {
                items.add(new MonthlyCashFlowItem(m.getDateTime(), m.getRevenue(), m.getExpenses(), m.getNotes(), null));
            }
            return new CashFlowResponse(cf.getId(), cf.getTotalCapital(), cf.getTotalLiability(), items);
        });
    }
}
