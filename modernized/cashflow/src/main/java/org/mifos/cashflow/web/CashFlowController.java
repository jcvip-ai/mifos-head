package org.mifos.cashflow.web;

import jakarta.validation.Valid;
import java.util.List;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowInput;
import org.mifos.cashflow.model.CashFlowTotals;
import org.mifos.cashflow.model.MonthlyCashFlowItem;
import org.mifos.cashflow.model.ValidationError;
import org.mifos.cashflow.service.CashFlowCalculator;
import org.mifos.cashflow.service.CashFlowStorageService;
import org.mifos.cashflow.service.CashFlowValidationService;
import org.mifos.cashflow.service.PeriodService;
import org.mifos.cashflow.web.CashFlowDtos.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cashflow")
public class CashFlowController {
    private final PeriodService periods;
    private final CashFlowValidationService validation;
    private final CashFlowCalculator calculator;
    private final CashFlowStorageService storage;
    private final ErrorBodyFactory errors;

    public CashFlowController(PeriodService periods, CashFlowValidationService validation,
                              CashFlowCalculator calculator, CashFlowStorageService storage,
                              ErrorBodyFactory errors) {
        this.periods = periods;
        this.validation = validation;
        this.calculator = calculator;
        this.storage = storage;
        this.errors = errors;
    }

    @PostMapping("/months")
    public List<Month> months(@Valid @RequestBody MonthsRequest r) {
        return periods.cashFlowFor(r.startYear(), r.startMonth(), r.numberOfMonths()).stream().map(Month::of).toList();
    }

    @PostMapping("/boundaries")
    public CashFlowBoundary boundaries(@Valid @RequestBody BoundariesRequest r) {
        return periods.boundaries(r.firstDueDate(), r.lastDueDate());
    }

    @PostMapping("/forms/by-months")
    public FormResponse formByMonths(@Valid @RequestBody FormByMonthsRequest r) {
        return form(periods.formByMonths(r.startYear(), r.startMonth(), r.numberOfMonths(),
                r.captureCapitalLiabilityInfo(), r.loanAmount(), r.indebtednessRatio()));
    }

    @PostMapping("/forms/by-due-dates")
    public FormResponse formByDueDates(@Valid @RequestBody FormByDueDatesRequest r) {
        return form(periods.formByDueDates(r.firstDueDate(), r.lastDueDate(), r.captureCapitalLiabilityInfo(),
                r.loanAmount(), r.indebtednessRatio()));
    }

    @PostMapping("/validate")
    public ResponseEntity<?> validate(@Valid @RequestBody ValidateRequest r) {
        CashFlowInput input = new CashFlowInput(Boolean.TRUE.equals(r.captureCapitalLiabilityInfo()),
                r.loanAmount(), r.indebtednessRatio(), r.totalCapital(), r.totalLiability(), items(r.monthlyCashFlows()));
        List<ValidationError> found = validation.validate(input);
        if (!found.isEmpty()) {
            return ResponseEntity.status(422).body(errors.validationFailed(found));
        }
        CashFlowTotals t = calculator.computeTotals(input);
        return ResponseEntity.ok(new TotalsResponse(t.totalExpenses(), t.totalRevenues()));
    }

    @PostMapping
    public SaveResponse save(@Valid @RequestBody SaveRequest r) {
        return new SaveResponse(storage.save(r.totalCapital(), r.totalLiability(), items(r.monthlyCashFlows())));
    }

    @PostMapping("/repayment-capacity")
    public RepaymentResponse repaymentCapacity(@Valid @RequestBody RepaymentRequest r) {
        return new RepaymentResponse(calculator.repaymentCapacity(r.totalRevenues(), r.totalExpenses(),
                r.loanAmount(), r.installmentTotal()));
    }

    @PostMapping("/disbursement-adjustment")
    public List<AdjustedItem> disbursement(@Valid @RequestBody DisbursementRequest r) {
        return calculator.adjustForDisbursement(r.disbursementDate(), r.loanAmount(), items(r.monthlyCashFlows()))
                .stream().map(AdjustedItem::of).toList();
    }

    @PostMapping("/loan-account-cash-flow")
    public LoanAccountResponse loanAccount(@Valid @RequestBody LoanAccountRequest r) {
        List<CumulativeItem> months = calculator.toLoanAccountCashFlow(items(r.monthlyCashFlows()))
                .stream().map(CumulativeItem::of).toList();
        return new LoanAccountResponse(months, r.totalCapital(), r.totalLiability());
    }

    private static FormResponse form(CashFlowInput in) {
        return new FormResponse(in.months().stream().map(Month::of).toList(), in.captureCapitalLiabilityInfo(),
                in.loanAmount(), in.indebtednessRatio());
    }

    private static List<MonthlyCashFlowItem> items(List<Month> months) {
        return months == null ? null : months.stream().map(Month::toItem).toList();
    }
}
