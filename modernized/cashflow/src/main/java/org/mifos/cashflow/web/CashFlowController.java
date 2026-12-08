package org.mifos.cashflow.web;

import java.util.List;

import jakarta.validation.Valid;
import org.mifos.cashflow.model.AdjustedMonthlyCashFlow;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.LoanAccountCashFlow;
import org.mifos.cashflow.model.MonthlyCashFlowForm;
import org.mifos.cashflow.model.ValidationResult;
import org.mifos.cashflow.service.CashFlowService;
import org.mifos.cashflow.service.CashFlowValidationService;
import org.mifos.cashflow.web.CashFlowDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cash-flow")
public class CashFlowController {

    private final CashFlowService service;
    private final CashFlowValidationService validationService;
    private final ErrorMessageResolver resolver;

    public CashFlowController(CashFlowService service, CashFlowValidationService validationService,
            ErrorMessageResolver resolver) {
        this.service = service;
        this.validationService = validationService;
        this.resolver = resolver;
    }

    @PostMapping("/boundaries")
    public CashFlowBoundary boundaries(@Valid @RequestBody BoundaryRequest r) {
        return service.boundaries(r.firstDueDate(), r.lastDueDate());
    }

    @PostMapping("/months")
    public java.util.Map<String, List<MonthResponse>> months(@Valid @RequestBody MonthsRequest r) {
        return java.util.Map.of("monthlyCashFlows",
                toResponse(service.cashFlowFor(r.startYear(), r.startMonth(), r.numberOfMonths())));
    }

    @PostMapping("/forms/by-due-dates")
    public FormResponse byDueDates(@Valid @RequestBody ByDueDatesRequest r) {
        return toResponse(service.formByDueDates(r.firstDueDate(), r.lastDueDate(),
                r.captureCapitalLiabilityInfo(), r.loanAmount(), r.indebtednessRatio()));
    }

    @PostMapping("/forms/by-period")
    public FormResponse byPeriod(@Valid @RequestBody ByPeriodRequest r) {
        return toResponse(service.formByPeriod(r.startYear(), r.startMonth(), r.noOfMonths(), r.loanAmount(),
                r.indebtednessRatio(), r.captureCapitalLiabilityInfo()));
    }

    @PostMapping("/validation")
    public ResponseEntity<?> validate(@Valid @RequestBody FormRequest r) {
        CashFlowForm form = new CashFlowForm(toMonths(r.monthlyCashFlows()),
                Boolean.TRUE.equals(r.captureCapitalLiabilityInfo()), r.loanAmount(), r.indebtednessRatio(),
                r.totalCapital(), r.totalLiability());
        ValidationResult result = validationService.validate(form);
        if (!result.errors().isEmpty()) {
            List<ErrorItem> items = result.errors().stream()
                    .map(e -> new ErrorItem(e.code(), e.args(), resolver.resolve(e))).toList();
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ErrorsBody(items));
        }
        return ResponseEntity.ok(new TotalsResponse(result.totalRevenues(), result.totalExpenses()));
    }

    @PostMapping("/repayment-capacity")
    public RepaymentResponse repayment(@Valid @RequestBody RepaymentRequest r) {
        return new RepaymentResponse(service.repaymentCapacity(r.totalRevenues(), r.totalExpenses(),
                r.loanAmount(), r.totalInstallmentAmount()));
    }

    @PostMapping("/disbursement-adjustment")
    public java.util.Map<String, List<AdjustedItem>> disbursement(@Valid @RequestBody DisbursementRequest r) {
        CashFlowForm form = new CashFlowForm(toMonths(r.monthlyCashFlows()), false, r.loanAmount(), null, null, null);
        return java.util.Map.of("monthlyCashFlow",
                toItems(service.adjustForDisbursement(form, r.disbursementDate())));
    }

    @PostMapping("/loan-account-cash-flow")
    public AdjustedResponse loanAccount(@Valid @RequestBody SaveRequest r) {
        LoanAccountCashFlow lacf = service.toLoanAccountCashFlow(new CashFlowForm(toMonths(r.monthlyCashFlows()),
                false, null, null, r.totalCapital(), r.totalLiability()));
        return new AdjustedResponse(toItems(lacf.monthlyCashFlow()), lacf.totalCapital(), lacf.totalLiability());
    }

    @PostMapping
    public ResponseEntity<SaveResponse> save(@Valid @RequestBody SaveRequest r) {
        Integer id = service.save(toMonths(r.monthlyCashFlows()), r.totalCapital(), r.totalLiability());
        return ResponseEntity.status(HttpStatus.CREATED).body(new SaveResponse(id));
    }

    private static List<MonthlyCashFlowForm> toMonths(List<MonthRequest> in) {
        return in == null ? null : in.stream()
                .map(m -> new MonthlyCashFlowForm(m.month(), m.revenue(), m.expense(), m.notes())).toList();
    }

    private static List<MonthResponse> toResponse(List<MonthlyCashFlowForm> in) {
        return in.stream().map(m -> new MonthResponse(m.month(), m.revenue(), m.expense(), m.notes())).toList();
    }

    private static FormResponse toResponse(CashFlowForm f) {
        return new FormResponse(toResponse(f.getMonthlyCashFlows()), f.captureCapitalLiabilityInfo(),
                f.loanAmount(), f.indebtednessRatio());
    }

    private static List<AdjustedItem> toItems(List<AdjustedMonthlyCashFlow> in) {
        return in.stream().map(a -> new AdjustedItem(a.monthDate(), a.cumulativeCashFlow(), a.notes(), a.revenue(),
                a.expenses())).toList();
    }
}
