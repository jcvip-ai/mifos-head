package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowConstants;
import org.mifos.cashflow.model.CashFlowFormModel;
import org.mifos.cashflow.model.CumulativeLine;
import org.mifos.cashflow.model.MonthLine;
import org.springframework.stereotype.Service;

/** Legacy CashFlowController (prepare / retrieve / transform / disbursement) and the CashFlowForm calculations. */
@Service
public class CashFlowFormService {

    private final CashFlowService cashFlowService;
    private final CumulativeCashFlowCalculator calculator;

    public CashFlowFormService(CashFlowService cashFlowService, CumulativeCashFlowCalculator calculator) {
        this.cashFlowService = cashFlowService;
        this.calculator = calculator;
    }

    public CashFlowFormModel prepare(int startYear, int startMonth, int noOfMonths, BigDecimal loan, Double ratio,
                                     boolean flag) {
        List<MonthLine> months = cashFlowService.monthsFor(startYear, startMonth, BigDecimal.valueOf(noOfMonths));
        return CashFlowFormModel.of(flag, loan, ratio, null, null, months);
    }

    public CashFlowFormModel retrieve(LocalDate first, LocalDate last, boolean flag, BigDecimal loan, Double ratio) {
        CashFlowBoundary b = cashFlowService.getBoundary(first, last);
        List<MonthLine> months = cashFlowService.monthsFor(b.startYear(), b.startMonth(),
                BigDecimal.valueOf(b.numberOfMonths()));
        return CashFlowFormModel.of(flag, loan, ratio, null, null, months);
    }

    public List<CumulativeLine> cumulativeLines(List<MonthLine> months) {
        return calculator.cumulativeLines(months);
    }

    public List<CumulativeLine> monthlyDetails(List<MonthLine> months, LocalDate disbursement, BigDecimal loan) {
        return calculator.withDisbursement(months == null ? List.of() : months, disbursement, loan);
    }

    public BigDecimal repaymentCapacity(BigDecimal revenues, BigDecimal expenses, BigDecimal loan, BigDecimal installment) {
        if (revenues == null || expenses == null || loan == null || installment == null || installment.signum() == 0) {
            throw new InvalidCashFlowRequestException("repayment capacity inputs are missing or divisor is zero");
        }
        return revenues.subtract(expenses).add(loan).multiply(CashFlowConstants.HUNDRED)
                .divide(installment, CashFlowConstants.REPAYMENT_SCALE, CashFlowConstants.REPAYMENT_ROUNDING);
    }

    public BigDecimal totalBalance(BigDecimal revenues, BigDecimal expenses) {
        if (revenues == null || expenses == null) {
            throw new InvalidCashFlowRequestException("total revenues and expenses are required");
        }
        return revenues.subtract(expenses);
    }
}
