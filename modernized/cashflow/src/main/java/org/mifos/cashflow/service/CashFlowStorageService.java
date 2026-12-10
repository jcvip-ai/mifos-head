package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.util.List;
import org.mifos.cashflow.model.MonthlyCashFlowItem;
import org.mifos.cashflow.persistence.CashFlowEntity;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.mifos.cashflow.persistence.MonthlyCashFlowEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 舊 CashFlowServiceImpl.save（SVC:76-89）。 */
@Service
public class CashFlowStorageService {

    private final CashFlowRepository repository;

    public CashFlowStorageService(CashFlowRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Long save(BigDecimal capital, BigDecimal liability, List<MonthlyCashFlowItem> months) {
        CashFlowEntity cashFlow = new CashFlowEntity();
        if (months != null) {
            for (MonthlyCashFlowItem m : months) {
                // 舊行為：總資本與總負債在逐月迴圈內才複製（SVC:78-82），無月份則維持 null。
                cashFlow.setCapital(capital);
                cashFlow.setLiability(liability);
                MonthlyCashFlowEntity entity = new MonthlyCashFlowEntity();
                entity.setMonthYear(m.month());
                entity.setRevenue(m.revenue());
                entity.setExpense(m.expense());
                entity.setNotes(m.notes());
                cashFlow.getMonthlyCashFlows().add(entity);
            }
        }
        return repository.save(cashFlow).getId();
    }
}
