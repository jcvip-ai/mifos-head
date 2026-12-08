package org.mifos.cashflow.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** REST 請求與回應。必填只檢查請求形狀（D10）。 */
public final class CashFlowDtos {

    private static final String DATE = "uuuu-MM-dd";

    private CashFlowDtos() {
    }

    public record BoundaryRequest(
            @NotNull @JsonFormat(pattern = DATE, lenient = OptBoolean.FALSE) LocalDate firstDueDate,
            @NotNull @JsonFormat(pattern = DATE, lenient = OptBoolean.FALSE) LocalDate lastDueDate) {
    }

    public record MonthsRequest(@NotNull Integer startYear, @NotNull Integer startMonth,
            @NotNull Double numberOfMonths) {
    }

    public record MonthRequest(
            @NotNull @JsonFormat(pattern = DATE, lenient = OptBoolean.FALSE) LocalDate month,
            BigDecimal revenue, BigDecimal expense, String notes) {
    }

    public record MonthResponse(@JsonFormat(pattern = DATE) LocalDate month, BigDecimal revenue,
            BigDecimal expense, String notes) {
    }

    public record ByDueDatesRequest(
            @NotNull @JsonFormat(pattern = DATE, lenient = OptBoolean.FALSE) LocalDate firstDueDate,
            @NotNull @JsonFormat(pattern = DATE, lenient = OptBoolean.FALSE) LocalDate lastDueDate,
            Boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, BigDecimal indebtednessRatio) {
    }

    public record ByPeriodRequest(@NotNull Integer startYear, @NotNull Integer startMonth,
            @NotNull Double noOfMonths, BigDecimal loanAmount, BigDecimal indebtednessRatio,
            Boolean captureCapitalLiabilityInfo) {
    }

    public record FormRequest(List<@Valid @NotNull MonthRequest> monthlyCashFlows, Boolean captureCapitalLiabilityInfo,
            BigDecimal loanAmount, BigDecimal indebtednessRatio, BigDecimal totalCapital,
            BigDecimal totalLiability) {
    }

    public record FormResponse(List<MonthResponse> monthlyCashFlows, boolean captureCapitalLiabilityInfo,
            BigDecimal loanAmount, BigDecimal indebtednessRatio) {
    }

    public record TotalsResponse(BigDecimal totalRevenues, BigDecimal totalExpenses) {
    }

    public record RepaymentRequest(@NotNull BigDecimal totalRevenues, @NotNull BigDecimal totalExpenses,
            @NotNull BigDecimal loanAmount, @NotNull BigDecimal totalInstallmentAmount) {
    }

    public record RepaymentResponse(BigDecimal repaymentCapacity) {
    }

    public record DisbursementRequest(@NotNull List<@Valid @NotNull MonthRequest> monthlyCashFlows,
            BigDecimal loanAmount,
            @NotNull @JsonFormat(pattern = DATE, lenient = OptBoolean.FALSE) LocalDate disbursementDate) {
    }

    public record AdjustedItem(@JsonFormat(pattern = DATE) LocalDate monthDate, BigDecimal cumulativeCashFlow,
            String notes, BigDecimal revenue, BigDecimal expenses) {
    }

    public record AdjustedResponse(List<AdjustedItem> monthlyCashFlow, BigDecimal totalCapital,
            @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal totalLiability) {
    }

    public record SaveRequest(@NotNull List<@Valid @NotNull MonthRequest> monthlyCashFlows,
            BigDecimal totalCapital, BigDecimal totalLiability) {
    }

    public record SaveResponse(Integer id) {
    }

    public record ErrorItem(String code, List<Object> args, String message) {
    }

    public record ErrorsBody(List<ErrorItem> errors) {
    }

    public record BadRequestBody(String error, String message) {
    }
}
