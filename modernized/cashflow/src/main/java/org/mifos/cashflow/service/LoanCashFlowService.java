package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowDetail;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.LoanAccountCashFlow;
import org.mifos.cashflow.model.LoanSetup;
import org.mifos.cashflow.model.MonthlyCashFlowDetail;
import org.springframework.stereotype.Service;

@Service
public class LoanCashFlowService {

    private final CashFlowService cashFlowService;

    public LoanCashFlowService(CashFlowService cashFlowService) {
        this.cashFlowService = cashFlowService;
    }

    public CashFlowForm prepareCashFlowForm(int startYear, int startMonth, int noOfMonths, BigDecimal loanAmount,
            BigDecimal indebtednessRatio, boolean capture) {
        CashFlowDetail detail = new CashFlowDetail(null, null,
                cashFlowService.cashFlowFor(startYear, startMonth, noOfMonths));
        return new CashFlowForm(capture, loanAmount, indebtednessRatio, detail, null, null);
    }

    public CashFlowForm formFrom(LoanSetup setup) {
        CashFlowBoundary b = cashFlowService.boundary(setup.firstInstallmentDate(), setup.lastInstallmentDate());
        return prepareCashFlowForm(b.startYear(), b.startMonth(), b.numberOfMonths(), setup.loanAmount(),
                setup.indebtednessRatio(), setup.captureCapitalLiabilityInfo());
    }

    public List<LoanAccountCashFlow.Month> monthlyDetailsWithLoan(CashFlowForm form, LocalDate disbursementDate,
            double loanAmount) {
        BigDecimal loan = BigDecimal.valueOf(loanAmount);
        CashFlowDetail detail = form.cashFlowDetail();
        List<LoanAccountCashFlow.Month> result = new ArrayList<>();
        for (MonthlyCashFlowDetail month : detail.monthlyCashFlows()) {
            BigDecimal revenue = month.revenue();
            BigDecimal cumulative = detail.cumulativeCashFlow(month);
            LocalDate date = month.dateTime().toLocalDate();
            boolean sameMonth = date.getYear() == disbursementDate.getYear()
                    && date.getMonthValue() == disbursementDate.getMonthValue();
            if (sameMonth) {
                revenue = revenue == null ? loan : loan.add(revenue);
            }
            if (sameMonth || date.isAfter(disbursementDate)) {
                cumulative = cumulative == null ? loan : cumulative.add(loan);
            }
            result.add(new LoanAccountCashFlow.Month(month.dateTime(), revenue, month.expense(), cumulative,
                    month.notes()));
        }
        return result;
    }

    public LoanAccountCashFlow toLoanAccountCashFlow(CashFlowDetail detail) {
        List<LoanAccountCashFlow.Month> months = new ArrayList<>();
        for (MonthlyCashFlowDetail month : detail.monthlyCashFlows()) {
            months.add(new LoanAccountCashFlow.Month(month.dateTime(), month.revenue(), month.expense(),
                    detail.cumulativeCashFlow(month), month.notes()));
        }
        return new LoanAccountCashFlow(detail.totalCapital(), detail.totalLiability(), months);
    }
}
