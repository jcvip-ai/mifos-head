package org.mifos.cashflow.web;

import java.util.List;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowFormModel;
import org.mifos.cashflow.model.CumulativeLine;
import org.mifos.cashflow.model.MonthLine;
import org.mifos.cashflow.model.ValidationError;
import org.mifos.cashflow.service.CashFlowFormService;
import org.mifos.cashflow.service.CashFlowService;
import org.mifos.cashflow.service.CashFlowValidationService;
import org.mifos.cashflow.service.ErrorMessageResolver;
import org.mifos.cashflow.service.InvalidCashFlowRequestException;
import org.mifos.cashflow.web.dto.CashFlowDtos.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cashflow")
public class CashFlowController {

    private final CashFlowService cashFlowService;
    private final CashFlowFormService formService;
    private final CashFlowValidationService validationService;
    private final ErrorMessageResolver messages;

    public CashFlowController(CashFlowService cashFlowService, CashFlowFormService formService,
                              CashFlowValidationService validationService, ErrorMessageResolver messages) {
        this.cashFlowService = cashFlowService;
        this.formService = formService;
        this.validationService = validationService;
        this.messages = messages;
    }

    @PostMapping("/boundary")
    public BoundaryResponse boundary(@Valid @RequestBody BoundaryRequest r) {
        CashFlowBoundary b = cashFlowService.getBoundary(r.firstInstallmentDate(), r.lastInstallmentDate());
        return new BoundaryResponse(b.startMonth(), b.startYear(), b.numberOfMonths());
    }

    @PostMapping("/months")
    public MonthsResponse months(@Valid @RequestBody GenerateMonthsRequest r) {
        List<MonthLine> months = cashFlowService.monthsFor(r.startYear(), r.startMonth(), r.numberOfMonths());
        return new MonthsResponse(toDtos(months), null, null);
    }

    @PostMapping("/forms/prepare")
    public FormDto prepare(@Valid @RequestBody PrepareFormRequest r) {
        return toForm(formService.prepare(r.startYear(), r.startMonth(), r.noOfMonths(), r.loanAmount(),
                r.indebtednessRatio(), r.captureCapitalLiabilityInfo()));
    }

    @PostMapping("/forms/retrieve")
    public FormDto retrieve(@Valid @RequestBody RetrieveFormRequest r) {
        return toForm(formService.retrieve(r.firstInstallmentDate(), r.lastInstallmentDate(),
                r.captureCapitalLiabilityInfo(), r.loanAmount(), r.indebtednessRatio()));
    }

    @PostMapping("/validate")
    public ResponseEntity<ValidationResponse> validate(@Valid @RequestBody FormDto r) {
        CashFlowFormModel form = CashFlowFormModel.of(r.captureCapitalLiabilityInfo(), r.loanAmount(),
                r.indebtednessRatio(), r.totalCapital(), r.totalLiability(), toLines(r.monthlyCashFlows()));
        List<ValidationError> errors = validationService.validate(form);
        if (!errors.isEmpty()) {
            List<ErrorItem> items = errors.stream()
                    .map(e -> new ErrorItem(e.code(), e.args(), messages.resolve(e))).toList();
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(new ValidationResponse(false, items, null));
        }
        var t = validationService.totalsOf(form);
        return ResponseEntity.ok(new ValidationResponse(true, List.of(),
                new TotalsDto(t.totalExpenses(), t.totalRevenues())));
    }

    @PostMapping("/save")
    public SaveResponse save(@Valid @RequestBody CashFlowDetailsRequest r) {
        return new SaveResponse(cashFlowService.save(toLines(r.monthlyCashFlows()), r.totalCapital(), r.totalLiability()));
    }

    @PostMapping("/monthly-details")
    public MonthlyDetailsResponse monthlyDetails(@Valid @RequestBody DisbursementRequest r) {
        List<MonthLine> months = toLines(r.monthlyCashFlows());
        return new MonthlyDetailsResponse(toCumulative(formService.monthlyDetails(months, r.disbursementDate(),
                r.loanAmount())));
    }

    @PostMapping("/loan-account-cash-flow")
    public LoanCashFlowResponse loanAccountCashFlow(@Valid @RequestBody CashFlowDetailsRequest r) {
        CashFlowFormModel form = CashFlowFormModel.of(false, null, null, r.totalCapital(), r.totalLiability(),
                toLines(r.monthlyCashFlows()));
        return new LoanCashFlowResponse(toCumulative(formService.cumulativeLines(form.monthsOrEmpty())),
                form.totalCapital(), form.totalLiability());
    }

    @PostMapping("/repayment-capacity")
    public RepaymentCapacityResponse repaymentCapacity(@RequestBody RepaymentCapacityRequest r) {
        return new RepaymentCapacityResponse(formService.repaymentCapacity(r.totalRevenues(), r.totalExpenses(),
                r.loanAmount(), r.totalInstallmentAmount()));
    }

    @PostMapping("/total-balance")
    public TotalBalanceResponse totalBalance(@RequestBody TotalBalanceRequest r) {
        return new TotalBalanceResponse(formService.totalBalance(r.totalRevenues(), r.totalExpenses()));
    }

    private static List<MonthLine> toLines(List<MonthDto> dtos) {
        if (dtos == null) {
            return null;
        }
        return dtos.stream().map(d -> {
            if (d == null || d.month() == null) {
                throw new InvalidCashFlowRequestException("monthly cash flow element is null or has no month");
            }
            return new MonthLine(d.month(), d.revenue(), d.expense(), d.notes());
        }).toList();
    }

    private static List<MonthDto> toDtos(List<MonthLine> lines) {
        return lines.stream().map(l -> new MonthDto(l.month(), l.revenue(), l.expense(), l.notes())).toList();
    }

    private static List<CumulativeMonthDto> toCumulative(List<CumulativeLine> lines) {
        return lines.stream().map(l -> new CumulativeMonthDto(l.month(), l.revenue(), l.expense(), l.notes(),
                l.cumulativeCashFlow())).toList();
    }

    private static FormDto toForm(CashFlowFormModel f) {
        return new FormDto(f.captureCapitalLiabilityInfo(), f.loanAmount(), f.indebtednessRatio(), f.totalCapital(),
                f.totalLiability(), toDtos(f.monthsOrEmpty()));
    }
}
