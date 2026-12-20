package org.mifos.cashflow.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowDetail;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.LoanAccountCashFlow;
import org.mifos.cashflow.model.LoanSetup;
import org.mifos.cashflow.model.MonthlyCashFlowDetail;
import org.mifos.cashflow.service.CashFlowService;
import org.mifos.cashflow.service.LoanCashFlowService;
import org.mifos.cashflow.validation.CashFlowValidationService;
import org.springframework.context.MessageSource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cashflow")
public class CashFlowController {

    public record PrepareRequest(int startYear, int startMonth, int noOfMonths, BigDecimal loanAmount,
            BigDecimal indebtednessRatio, boolean captureCapitalLiabilityInfo) {
    }

    public record MonthlyWithLoanRequest(CashFlowForm form, LocalDate disbursementDate, double loanAmount) {
    }

    private final CashFlowService cashFlowService;
    private final LoanCashFlowService loanService;
    private final CashFlowValidationService validationService;
    private final MessageSource messageSource;

    public CashFlowController(CashFlowService cashFlowService, LoanCashFlowService loanService,
            CashFlowValidationService validationService, MessageSource messageSource) {
        this.cashFlowService = cashFlowService;
        this.loanService = loanService;
        this.validationService = validationService;
        this.messageSource = messageSource;
    }

    @GetMapping("/boundary")
    public CashFlowBoundary boundary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate firstInstallmentDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate lastInstallmentDate) {
        return cashFlowService.boundary(firstInstallmentDate, lastInstallmentDate);
    }

    @GetMapping("/months")
    public List<MonthlyCashFlowDetail> months(@RequestParam int startYear, @RequestParam int startMonth,
            @RequestParam double numberOfMonths) {
        return cashFlowService.cashFlowFor(startYear, startMonth, numberOfMonths);
    }

    @PostMapping
    public ResponseEntity<Map<String, Integer>> save(@RequestBody CashFlowDetail detail) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", cashFlowService.save(detail)));
    }

    @PostMapping("/validation")
    public ResponseEntity<?> validate(@RequestBody CashFlowForm form) {
        CashFlowValidationService.Result result = validationService.validate(form);
        if (!result.errors().isEmpty()) {
            List<ErrorItem> items = result.errors().stream().map(e -> new ErrorItem(e.code(), e.args(),
                    messageSource.getMessage(e.code(), e.args().toArray(), e.defaultText(), Locale.ENGLISH))).toList();
            return ResponseEntity.unprocessableEntity().body(items);
        }
        return ResponseEntity.ok(new CashFlowForm(form.captureCapitalLiabilityInfo(), form.loanAmount(),
                form.indebtednessRatio(), form.cashFlowDetail(), result.totals().totalRevenues(),
                result.totals().totalExpenses()));
    }

    @PostMapping("/loan-form/prepare")
    public CashFlowForm prepare(@RequestBody PrepareRequest r) {
        return loanService.prepareCashFlowForm(r.startYear(), r.startMonth(), r.noOfMonths(), r.loanAmount(),
                r.indebtednessRatio(), r.captureCapitalLiabilityInfo());
    }

    @PostMapping("/loan-form/from-setup")
    public CashFlowForm fromSetup(@RequestBody LoanSetup setup) {
        return loanService.formFrom(setup);
    }

    @PostMapping("/loan-form/monthly-with-loan")
    public List<LoanAccountCashFlow.Month> monthlyWithLoan(@RequestBody MonthlyWithLoanRequest r) {
        return loanService.monthlyDetailsWithLoan(r.form(), r.disbursementDate(), r.loanAmount());
    }

    @PostMapping("/loan-account-cashflow")
    public LoanAccountCashFlow loanAccountCashFlow(@RequestBody CashFlowDetail detail) {
        return loanService.toLoanAccountCashFlow(detail);
    }
}
