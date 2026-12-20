package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.util.List;
import org.mifos.cashflow.dto.CashFlowFormDto;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;
import org.springframework.stereotype.Component;

@Component
public class CashFlowFormAssembler {

    /** items == null means "no detail": capital and liability become zero and the month list is empty. */
    public CashFlowFormDto assemble(List<MonthlyCashFlowItem> items, BigDecimal totalCapital, BigDecimal totalLiability,
                                    boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, Double indebtednessRatio) {
        if (items == null) {
            return new CashFlowFormDto(List.of(), BigDecimal.ZERO, BigDecimal.ZERO, captureCapitalLiabilityInfo,
                    loanAmount, indebtednessRatio, null, null);
        }
        return new CashFlowFormDto(List.copyOf(items), totalCapital, totalLiability, captureCapitalLiabilityInfo,
                loanAmount, indebtednessRatio, null, null);
    }
}
