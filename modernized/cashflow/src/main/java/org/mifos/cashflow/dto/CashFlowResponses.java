package org.mifos.cashflow.dto;

import java.math.BigDecimal;
import java.util.List;
import org.mifos.cashflow.validation.ValidationError;

public final class CashFlowResponses {
    private CashFlowResponses() {
    }

    public record SavedResponse(Long id) {
    }

    public record CashFlowResponse(Long id, BigDecimal totalCapital, BigDecimal totalLiability,
                                   List<MonthlyCashFlowItem> monthlyCashFlows) {
    }

    public record LoanDetailResponse(List<MonthlyCashFlowItem> monthlyCashFlows) {
    }

    public record ValidationOkResponse(List<ValidationError> errors, BigDecimal totalExpenses,
                                       BigDecimal totalRevenues) {
    }
}
