package org.mifos.cashflow.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.mifos.cashflow.model.CumulativeMonth;
import org.mifos.cashflow.model.MonthlyCashFlowItem;

public final class CashFlowDtos {
    private CashFlowDtos() {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Month(@NotNull LocalDate month, BigDecimal revenue, BigDecimal expense, String notes) {
        MonthlyCashFlowItem toItem() {
            return new MonthlyCashFlowItem(month, revenue, expense, notes);
        }

        static Month of(MonthlyCashFlowItem i) {
            return new Month(i.month(), i.revenue(), i.expense(), i.notes());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CumulativeItem(LocalDate month, BigDecimal cumulativeCashFlow, String notes, BigDecimal revenue,
                                 BigDecimal expense) {
        static CumulativeItem of(CumulativeMonth c) {
            return new CumulativeItem(c.month(), c.cumulativeCashFlow(), c.notes(), c.revenue(), c.expense());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AdjustedItem(LocalDate month, BigDecimal revenue, BigDecimal expense, String notes,
                               BigDecimal cumulativeCashFlow) {
        static AdjustedItem of(CumulativeMonth c) {
            return new AdjustedItem(c.month(), c.revenue(), c.expense(), c.notes(), c.cumulativeCashFlow());
        }
    }

    public record MonthsRequest(@NotNull Integer startYear, @NotNull @Min(1) @Max(12) Integer startMonth,
                                @NotNull Double numberOfMonths) {
    }

    public record BoundariesRequest(@NotNull LocalDate firstDueDate, @NotNull LocalDate lastDueDate) {
    }

    public record FormByMonthsRequest(@NotNull Integer startYear, @NotNull Integer startMonth,
                                      @NotNull Double numberOfMonths, BigDecimal loanAmount, Double indebtednessRatio,
                                      Boolean captureCapitalLiabilityInfo) {
    }

    public record FormByDueDatesRequest(@NotNull LocalDate firstDueDate, @NotNull LocalDate lastDueDate,
                                        BigDecimal loanAmount, Double indebtednessRatio,
                                        Boolean captureCapitalLiabilityInfo, BigDecimal repaymentCapacity) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FormResponse(List<Month> monthlyCashFlows, boolean captureCapitalLiabilityInfo,
                               BigDecimal loanAmount, Double indebtednessRatio) {
    }

    public record ValidateRequest(Boolean captureCapitalLiabilityInfo, BigDecimal loanAmount,
                                  Double indebtednessRatio, BigDecimal totalCapital, BigDecimal totalLiability,
                                  List<@NotNull @Valid Month> monthlyCashFlows) {
    }

    public record TotalsResponse(BigDecimal totalExpenses, BigDecimal totalRevenues) {
    }

    public record SaveRequest(BigDecimal totalCapital, BigDecimal totalLiability,
                              List<@NotNull @Valid Month> monthlyCashFlows) {
    }

    public record SaveResponse(Long id) {
    }

    public record RepaymentRequest(@NotNull BigDecimal totalRevenues, @NotNull BigDecimal totalExpenses,
                                   @NotNull BigDecimal loanAmount, @NotNull BigDecimal installmentTotal) {
    }

    public record RepaymentResponse(BigDecimal repaymentCapacity) {
    }

    public record DisbursementRequest(@NotNull LocalDate disbursementDate, BigDecimal loanAmount,
                                      List<@NotNull @Valid Month> monthlyCashFlows) {
    }

    public record LoanAccountRequest(List<@NotNull @Valid Month> monthlyCashFlows, BigDecimal totalCapital,
                                     BigDecimal totalLiability) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LoanAccountResponse(List<CumulativeItem> monthlyCashFlows, BigDecimal totalCapital,
                                      BigDecimal totalLiability) {
    }
}
