package org.mifos.cashflow.api;

import java.util.List;
import org.mifos.cashflow.api.dto.CashFlowDetailRequest;
import org.mifos.cashflow.api.dto.CashFlowFormRequest;
import org.mifos.cashflow.model.CashFlowData;
import org.mifos.cashflow.model.CashFlowFormData;
import org.mifos.cashflow.model.MonthlyEntry;
import org.springframework.stereotype.Component;

@Component
public class RequestMapper {

    /** BR2.3: a missing or null cashFlowDetail becomes capital 0, liability 0, no months. */
    public CashFlowData toData(CashFlowDetailRequest detail) {
        if (detail == null) {
            return CashFlowData.empty();
        }
        List<MonthlyEntry> months = detail.monthlyCashFlows().stream()
                .map(m -> new MonthlyEntry(m.monthDate(), m.revenue(), m.expense(), m.notes())).toList();
        return new CashFlowData(detail.totalCapital(), detail.totalLiability(), months);
    }

    public CashFlowFormData toForm(CashFlowFormRequest r) {
        return new CashFlowFormData(Boolean.TRUE.equals(r.captureCapitalLiabilityInfo()), r.loanAmount(),
                r.indebtednessRatio(), toData(r.cashFlowDetail()));
    }
}
