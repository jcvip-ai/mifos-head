package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowConstants;
import org.mifos.cashflow.model.CashFlowFormModel;
import org.mifos.cashflow.model.CumulativeLine;
import org.mifos.cashflow.model.MonthLine;
import org.springframework.stereotype.Service;

/** 舊 CashFlowController.java 與 CashFlowForm.java:134-141。 */
@Service
public class CashFlowFormService {
    private final CashFlowService cashFlowService;
    private final CumulativeCashFlowCalculator calculator;

    public CashFlowFormService(CashFlowService cashFlowService, CumulativeCashFlowCalculator calculator) {
        this.cashFlowService = cashFlowService;
        this.calculator = calculator;
    }

    public CashFlowFormModel prepare(int startYear, int startMonth, int noOfMonths, BigDecimal loanAmount,
                                     Double indebtednessRatio, boolean capture) {
        List<MonthLine> months = cashFlowService.months(startYear, startMonth, BigDecimal.valueOf(noOfMonths));
        return new CashFlowFormModel(capture, loanAmount, indebtednessRatio, null, null, months);
    }

    public CashFlowFormModel retrieve(LocalDate first, LocalDate last, boolean capture, BigDecimal loanAmount,
                                      Double indebtednessRatio) {
        CashFlowBoundary b = cashFlowService.boundary(first, last);
        List<MonthLine> months = cashFlowService.months(b.startYear(), b.startMonth(), BigDecimal.valueOf(b.numberOfMonths()));
        return new CashFlowFormModel(capture, loanAmount, indebtednessRatio, null, null, months);
    }

    public List<CumulativeLine> transform(List<MonthLine> months) {
        return calculator.transform(months);
    }

    public List<CumulativeLine> monthlyDetails(List<MonthLine> months, LocalDate disbursement, BigDecimal loanAmount) {
        return calculator.withDisbursement(months, disbursement, loanAmount);
    }

    /** 舊 CashFlowForm.java:138-141；除數為 0 或輸入為空 → 拒絕。 */
    public BigDecimal repaymentCapacity(BigDecimal revenues, BigDecimal expenses, BigDecimal loan, BigDecimal installment) {
        if (revenues == null || expenses == null || loan == null || installment == null || installment.signum() == 0) {
            throw new InvalidCashFlowRequestException("invalid repayment capacity input");
        }
        return revenues.subtract(expenses).add(loan).multiply(CashFlowConstants.HUNDRED)
                .divide(installment, CashFlowConstants.REPAYMENT_SCALE, RoundingMode.HALF_UP);
    }

    /** 舊 CashFlowForm.java:134-136。 */
    public BigDecimal totalBalance(BigDecimal revenues, BigDecimal expenses) {
        if (revenues == null || expenses == null) {
            throw new InvalidCashFlowRequestException("invalid total balance input");
        }
        return revenues.subtract(expenses);
    }
}
