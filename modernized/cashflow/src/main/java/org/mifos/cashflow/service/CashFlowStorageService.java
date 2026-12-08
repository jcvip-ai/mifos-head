package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.util.List;
import org.mifos.cashflow.model.MonthlyCashFlowItem;
import org.mifos.cashflow.persistence.CashFlowEntity;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.mifos.cashflow.persistence.MonthlyCashFlowEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CashFlowStorageService {
    private final CashFlowRepository repository;

    public CashFlowStorageService(CashFlowRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Long save(BigDecimal capital, BigDecimal liability, List<MonthlyCashFlowItem> m) {
        CashFlowEntity entity = new CashFlowEntity();
        if (m != null && !m.isEmpty()) {
            // 舊 CashFlowServiceImpl.java:78-82：資本與負債在逐月迴圈內才複製
            entity.setCapital(capital);
            entity.setLiability(liability);
            for (MonthlyCashFlowItem item : m) {
                entity.getMonthlyCashFlows().add(
                        new MonthlyCashFlowEntity(item.month(), item.revenue(), item.expense(), item.notes()));
            }
        }
        return repository.save(entity).getId();
    }
}
