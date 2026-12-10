package org.mifos.cashflow.web;

import static org.mifos.cashflow.web.CashFlowDtos.fromModel;
import static org.mifos.cashflow.web.CashFlowDtos.toModel;

import jakarta.validation.Valid;
import java.util.List;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowInput;
import org.mifos.cashflow.model.CashFlowTotals;
import org.mifos.cashflow.model.ValidationError;
import org.mifos.cashflow.service.CashFlowCalculator;
import org.mifos.cashflow.service.CashFlowStorageService;
import org.mifos.cashflow.service.CashFlowValidationService;
import org.mifos.cashflow.service.PeriodService;
import org.mifos.cashflow.web.CashFlowDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 取代舊 Web Flow 的 CashFlowController（9 個 POST 端點）。 */
@RestController
@RequestMapping("/api/cashflow")
public class CashFlowController {

    private final PeriodService periodService;
    private final CashFlowValidationService validationService;
    private final CashFlowCalculator calculator;
    private final CashFlowStorageService storageService;
    private final ErrorBodyFactory errorBodyFactory;

    public CashFlowController(PeriodService periodService, CashFlowValidationService validationService,
                              CashFlowCalculator calculator, CashFlowStorageService storageService,
                              ErrorBodyFactory errorBodyFactory) {
        this.periodService = periodService;
        this.validationService = validationService;
        this.calculator = calculator;
        this.storageService = storageService;
        this.errorBodyFactory = errorBodyFactory;
    }

    @PostMapping("/months")
    public List<Item> months(@RequestBody @Valid MonthsRequest r) {
        return fromModel(periodService.cashFlowFor(r.startYear(), r.startMonth(), r.numberOfMonths()));
    }

    @PostMapping("/boundaries")
    public BoundaryView boundaries(@RequestBody @Valid BoundariesRequest r) {
        CashFlowBoundary b = periodService.boundaries(r.firstDueDate(), r.lastDueDate());
        return new BoundaryView(b.startMonth(), b.startYear(), b.numberOfMonths());
    }

    @PostMapping("/forms/by-months")
    public FormView formByMonths(@RequestBody @Valid FormByMonthsRequest r) {
        return view(periodService.formByMonths(r.startYear(), r.startMonth(), r.numberOfMonths(),
                Boolean.TRUE.equals(r.captureCapitalLiabilityInfo()), r.loanAmount(), r.indebtednessRatio()));
    }

    @PostMapping("/forms/by-due-dates")
    public FormView formByDueDates(@RequestBody @Valid FormByDueDatesRequest r) {
        return view(periodService.formByDueDates(r.firstDueDate(), r.lastDueDate(),
                Boolean.TRUE.equals(r.captureCapitalLiabilityInfo()), r.loanAmount(), r.indebtednessRatio()));
    }

    @PostMapping("/validate")
    public ResponseEntity<?> validate(@RequestBody @Valid ValidateRequest r) {
        CashFlowInput input = new CashFlowInput(Boolean.TRUE.equals(r.captureCapitalLiabilityInfo()), r.loanAmount(),
                r.indebtednessRatio(), r.totalCapital(), r.totalLiability(), toModel(r.monthlyCashFlows()));
        List<ValidationError> errors = validationService.validate(input);
        if (!errors.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(errorBodyFactory.validation(errors));
        }
        CashFlowTotals totals = calculator.computeTotals(input);
        return ResponseEntity.ok(new TotalsView(totals.totalExpenses(), totals.totalRevenues()));
    }

    @PostMapping
    public IdView save(@RequestBody @Valid SaveRequest r) {
        return new IdView(storageService.save(r.totalCapital(), r.totalLiability(), toModel(r.monthlyCashFlows())));
    }

    @PostMapping("/repayment-capacity")
    public RepaymentView repaymentCapacity(@RequestBody @Valid RepaymentRequest r) {
        return new RepaymentView(calculator.repaymentCapacity(r.totalRevenues(), r.totalExpenses(), r.loanAmount(),
                r.installmentTotal()));
    }

    @PostMapping("/disbursement-adjustment")
    public List<CumulativeView> disbursement(@RequestBody @Valid DisbursementRequest r) {
        return calculator.adjustForDisbursement(r.disbursementDate(), r.loanAmount(), toModel(r.monthlyCashFlows()))
                .stream().map(CumulativeView::from).toList();
    }

    @PostMapping("/loan-account-cash-flow")
    public LoanAccountView loanAccountCashFlow(@RequestBody @Valid LoanAccountRequest r) {
        List<CumulativeView> months = calculator.toLoanAccountCashFlow(toModel(r.monthlyCashFlows()))
                .stream().map(CumulativeView::from).toList();
        return new LoanAccountView(months, r.totalCapital(), r.totalLiability());
    }

    private static FormView view(CashFlowInput form) {
        return new FormView(fromModel(form.months()), form.captureCapitalLiabilityInfo(), form.loanAmount(),
                form.indebtednessRatio());
    }
}
