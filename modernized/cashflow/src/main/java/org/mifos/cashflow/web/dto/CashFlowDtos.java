package org.mifos.cashflow.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** E1～E10 的請求與回應型別（C6）。結構欄位由 Bean Validation 偵測，業務欄位不加 @NotNull。 */
public final class CashFlowDtos {
    private CashFlowDtos() {
    }

    public record MonthDto(@NotNull LocalDate month, BigDecimal revenue, BigDecimal expense, String notes) {
    }

    public record CumulativeMonthDto(LocalDate month, BigDecimal revenue, BigDecimal expense, String notes,
                                     BigDecimal cumulativeCashFlow) {
    }

    public record ErrorItem(String code, List<String> args, String message) {
    }

    public record TotalsDto(BigDecimal totalExpenses, BigDecimal totalRevenues) {
    }

    public record ValidationResponse(boolean valid, List<ErrorItem> errors, TotalsDto totals) {
    }

    public record BoundaryRequest(@NotNull LocalDate firstInstallmentDate, @NotNull LocalDate lastInstallmentDate) {
    }

    public record BoundaryResponse(int startMonth, int startYear, int numberOfMonths) {
    }

    public record GenerateMonthsRequest(@NotNull Integer startYear, @NotNull @Min(1) @Max(12) Integer startMonth,
                                        @NotNull BigDecimal numberOfMonths) {
    }

    public record MonthsResponse(List<MonthDto> monthlyCashFlows, BigDecimal totalCapital, BigDecimal totalLiability) {
    }

    public record PrepareFormRequest(@NotNull Integer startYear, @NotNull @Min(1) @Max(12) Integer startMonth,
                                     @NotNull Integer noOfMonths, BigDecimal loanAmount, Double indebtednessRatio,
                                     @NotNull Boolean captureCapitalLiabilityInfo) {
    }

    public record RetrieveFormRequest(@NotNull LocalDate firstInstallmentDate, @NotNull LocalDate lastInstallmentDate,
                                      @NotNull Boolean captureCapitalLiabilityInfo, BigDecimal loanAmount,
                                      Double indebtednessRatio, BigDecimal repaymentCapacity) {
    }

    public record FormDto(@NotNull Boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, Double indebtednessRatio,
                          BigDecimal totalCapital, BigDecimal totalLiability,
                          List<@NotNull @Valid MonthDto> monthlyCashFlows) {
    }

    public record CashFlowDetailsRequest(List<@NotNull @Valid MonthDto> monthlyCashFlows,
                                         BigDecimal totalCapital, BigDecimal totalLiability) {
    }

    public record SaveResponse(Integer id) {
    }

    public record DisbursementRequest(List<@NotNull @Valid MonthDto> monthlyCashFlows,
                                      @NotNull LocalDate disbursementDate, BigDecimal loanAmount) {
    }

    public record MonthlyDetailsResponse(List<CumulativeMonthDto> monthlyCashFlows) {
    }

    public record LoanCashFlowResponse(List<CumulativeMonthDto> monthlyCashFlows, BigDecimal totalCapital,
                                       BigDecimal totalLiability) {
    }

    public record RepaymentCapacityRequest(@NotNull BigDecimal totalRevenues, @NotNull BigDecimal totalExpenses,
                                           @NotNull BigDecimal loanAmount, @NotNull BigDecimal totalInstallmentAmount) {
    }

    public record RepaymentCapacityResponse(BigDecimal repaymentCapacity) {
    }

    public record TotalBalanceRequest(@NotNull BigDecimal totalRevenues, @NotNull BigDecimal totalExpenses) {
    }

    public record TotalBalanceResponse(BigDecimal totalBalance) {
    }
}
