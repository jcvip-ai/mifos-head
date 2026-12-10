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

/** REST 請求與回應 DTO。結構欄位用 Bean Validation 偵測（缺漏或格式錯 → 400）。 */
public final class CashFlowDtos {

    private CashFlowDtos() {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(@NotNull LocalDate month, BigDecimal revenue, BigDecimal expense, String notes) {
        static Item from(MonthlyCashFlowItem m) {
            return new Item(m.month(), m.revenue(), m.expense(), m.notes());
        }

        MonthlyCashFlowItem toModel() {
            return new MonthlyCashFlowItem(month, revenue, expense, notes);
        }
    }

    static List<MonthlyCashFlowItem> toModel(List<Item> items) {
        return items == null ? null : items.stream().map(Item::toModel).toList();
    }

    static List<Item> fromModel(List<MonthlyCashFlowItem> items) {
        return items.stream().map(Item::from).toList();
    }

    public record MonthsRequest(@NotNull Integer startYear, @NotNull @Min(1) @Max(12) Integer startMonth,
                                @NotNull Double numberOfMonths) {
    }

    public record BoundariesRequest(@NotNull LocalDate firstDueDate, @NotNull LocalDate lastDueDate) {
    }

    public record FormByMonthsRequest(@NotNull Integer startYear, @NotNull Integer startMonth,
                                      @NotNull Double numberOfMonths, BigDecimal loanAmount,
                                      Double indebtednessRatio, Boolean captureCapitalLiabilityInfo) {
    }

    /** repaymentCapacity 只為相容而接收，忽略（舊 CTL:66-72）。 */
    public record FormByDueDatesRequest(@NotNull LocalDate firstDueDate, @NotNull LocalDate lastDueDate,
                                        BigDecimal loanAmount, Double indebtednessRatio,
                                        Boolean captureCapitalLiabilityInfo, BigDecimal repaymentCapacity) {
    }

    public record ValidateRequest(Boolean captureCapitalLiabilityInfo, BigDecimal loanAmount,
                                  Double indebtednessRatio, BigDecimal totalCapital, BigDecimal totalLiability,
                                  List<@NotNull @Valid Item> monthlyCashFlows) {
    }

    public record SaveRequest(BigDecimal totalCapital, BigDecimal totalLiability,
                              List<@NotNull @Valid Item> monthlyCashFlows) {
    }

    public record RepaymentRequest(@NotNull BigDecimal totalRevenues, @NotNull BigDecimal totalExpenses,
                                   @NotNull BigDecimal loanAmount, @NotNull BigDecimal installmentTotal) {
    }

    public record DisbursementRequest(@NotNull LocalDate disbursementDate, BigDecimal loanAmount,
                                      List<@NotNull @Valid Item> monthlyCashFlows) {
    }

    public record LoanAccountRequest(List<@NotNull @Valid Item> monthlyCashFlows, BigDecimal totalCapital,
                                     BigDecimal totalLiability) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BoundaryView(int startMonth, int startYear, long numberOfMonths) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FormView(List<Item> monthlyCashFlows, boolean captureCapitalLiabilityInfo, BigDecimal loanAmount,
                           Double indebtednessRatio) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TotalsView(BigDecimal totalExpenses, BigDecimal totalRevenues) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record IdView(Long id) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RepaymentView(BigDecimal repaymentCapacity) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CumulativeView(LocalDate month, BigDecimal cumulativeCashFlow, String notes, BigDecimal revenue,
                                 BigDecimal expense) {
        static CumulativeView from(CumulativeMonth m) {
            return new CumulativeView(m.month(), m.cumulativeCashFlow(), m.notes(), m.revenue(), m.expense());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LoanAccountView(List<CumulativeView> monthlyCashFlows, BigDecimal totalCapital,
                                  BigDecimal totalLiability) {
    }

    public record ErrorItem(String code, List<String> args, String message) {
    }

    public record ErrorBody(List<ErrorItem> errors) {
    }
}
