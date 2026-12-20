package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.mifos.cashflow.calc.CashFlowCalculator;
import org.mifos.cashflow.dto.CashFlowBoundary;
import org.mifos.cashflow.dto.CashFlowFormDto;
import org.mifos.cashflow.dto.LoanAccountCashFlowDto;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;
import org.mifos.cashflow.web.InvalidRequestException;
import org.springframework.stereotype.Service;

@Service
public class LoanCashFlowService {

    private final CashFlowPeriodService periodService;
    private final CashFlowFormAssembler assembler;
    private final CashFlowCalculator calculator;

    public LoanCashFlowService(CashFlowPeriodService periodService, CashFlowFormAssembler assembler,
                               CashFlowCalculator calculator) {
        this.periodService = periodService;
        this.assembler = assembler;
        this.calculator = calculator;
    }

    public CashFlowFormDto prepareForm(int startYear, int startMonth, double numberOfMonths, BigDecimal loanAmount,
                                       Double indebtednessRatio, boolean captureCapitalLiabilityInfo) {
        List<MonthlyCashFlowItem> rows = periodService.cashFlowFor(startYear, startMonth, numberOfMonths);
        return assembler.assemble(rows, BigDecimal.ZERO, BigDecimal.ZERO, captureCapitalLiabilityInfo, loanAmount,
                indebtednessRatio);
    }

    public CashFlowFormDto formFromDates(LocalDate firstInstallment, LocalDate lastInstallment, BigDecimal loanAmount,
                                         Double indebtednessRatio, boolean captureCapitalLiabilityInfo) {
        CashFlowBoundary b = periodService.getCashFlowBoundary(firstInstallment, lastInstallment);
        return prepareForm(b.year(), b.month(), b.numberOfMonths(), loanAmount, indebtednessRatio,
                captureCapitalLiabilityInfo);
    }

    public List<MonthlyCashFlowItem> adjustForLoan(List<MonthlyCashFlowItem> months, LocalDate disbursementDate,
                                                   BigDecimal loanAmount) {
        if (loanAmount == null) {
            throw new InvalidRequestException("loanAmount", "loanAmount is required");
        }
        if (disbursementDate == null) {
            throw new InvalidRequestException("disbursementDate", "disbursementDate is required");
        }
        YearMonth disbursementMonth = YearMonth.from(disbursementDate);
        List<MonthlyCashFlowItem> result = new ArrayList<>();
        for (MonthlyCashFlowItem item : months == null ? List.<MonthlyCashFlowItem>of() : months) {
            LocalDate date = item.dateTime().toLocalDate();
            boolean sameMonth = YearMonth.from(date).equals(disbursementMonth);
            BigDecimal revenue = item.revenue();
            if (sameMonth) {
                revenue = revenue == null ? loanAmount : loanAmount.add(revenue);
            }
            BigDecimal cumulative = item.cumulativeCashFlow();
            if (sameMonth || date.isAfter(disbursementDate)) {
                cumulative = cumulative == null ? loanAmount : cumulative.add(loanAmount);
            }
            result.add(new MonthlyCashFlowItem(item.dateTime(), revenue, item.expenses(), item.notes(), cumulative));
        }
        return result;
    }

    public LoanAccountCashFlowDto toLoanAccountCashFlow(List<MonthlyCashFlowItem> months, BigDecimal totalCapital,
                                                        BigDecimal totalLiability) {
        List<MonthlyCashFlowItem> all = months == null ? List.of() : months;
        List<LoanAccountCashFlowDto.Month> result = new ArrayList<>();
        for (MonthlyCashFlowItem item : all) {
            result.add(new LoanAccountCashFlowDto.Month(item.dateTime(),
                    calculator.cumulativeCashFlow(all, item.dateTime())));
        }
        return new LoanAccountCashFlowDto(totalCapital, totalLiability, result);
    }
}
