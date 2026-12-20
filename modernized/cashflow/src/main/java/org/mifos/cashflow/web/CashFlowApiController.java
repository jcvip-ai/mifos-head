package org.mifos.cashflow.web;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.mifos.cashflow.dto.CashFlowBoundary;
import org.mifos.cashflow.dto.CashFlowFormDto;
import org.mifos.cashflow.dto.CashFlowRequests.BoundaryRequest;
import org.mifos.cashflow.dto.CashFlowRequests.FormRequest;
import org.mifos.cashflow.dto.CashFlowRequests.LoanAccountRequest;
import org.mifos.cashflow.dto.CashFlowRequests.LoanDetailRequest;
import org.mifos.cashflow.dto.CashFlowRequests.SaveRequest;
import org.mifos.cashflow.dto.CashFlowResponses.CashFlowResponse;
import org.mifos.cashflow.dto.CashFlowResponses.LoanDetailResponse;
import org.mifos.cashflow.dto.CashFlowResponses.SavedResponse;
import org.mifos.cashflow.dto.CashFlowResponses.ValidationOkResponse;
import org.mifos.cashflow.dto.LoanAccountCashFlowDto;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;
import org.mifos.cashflow.service.CashFlowPeriodService;
import org.mifos.cashflow.service.CashFlowStorageService;
import org.mifos.cashflow.service.LoanCashFlowService;
import org.mifos.cashflow.validation.CashFlowValidationService;
import org.mifos.cashflow.validation.ValidationError;
import org.mifos.cashflow.validation.ValidationResult;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cashflow")
public class CashFlowApiController {

    private final CashFlowPeriodService periodService;
    private final CashFlowValidationService validationService;
    private final CashFlowStorageService storageService;
    private final LoanCashFlowService loanService;
    private final MessageSource messageSource;

    public CashFlowApiController(CashFlowPeriodService periodService, CashFlowValidationService validationService,
                                 CashFlowStorageService storageService, LoanCashFlowService loanService,
                                 MessageSource messageSource) {
        this.periodService = periodService;
        this.validationService = validationService;
        this.storageService = storageService;
        this.loanService = loanService;
        this.messageSource = messageSource;
    }

    @PostMapping("/boundaries")
    public CashFlowBoundary boundaries(@RequestBody BoundaryRequest request) {
        require(request, "body");
        require(request.firstInstallmentDate(), "firstInstallmentDate");
        require(request.lastInstallmentDate(), "lastInstallmentDate");
        return periodService.getCashFlowBoundary(request.firstInstallmentDate(), request.lastInstallmentDate());
    }

    @PostMapping("/forms")
    public CashFlowFormDto forms(@RequestBody FormRequest request) {
        require(request, "body");
        boolean capture = Boolean.TRUE.equals(request.captureCapitalLiabilityInfo());
        LocalDate first = request.firstInstallmentDate();
        LocalDate last = request.lastInstallmentDate();
        if (first != null && last != null) {
            return loanService.formFromDates(first, last, request.loanAmount(), request.indebtednessRatio(), capture);
        }
        require(request.startYear(), "startYear");
        require(request.startMonth(), "startMonth");
        require(request.numberOfMonths(), "numberOfMonths");
        return loanService.prepareForm(request.startYear(), request.startMonth(), request.numberOfMonths(),
                request.loanAmount(), request.indebtednessRatio(), capture);
    }

    @PostMapping("/validate")
    public ResponseEntity<Object> validate(@RequestBody CashFlowFormDto form) {
        require(form, "body");
        List<MonthlyCashFlowItem> months = form.monthlyCashFlows() == null ? List.of() : form.monthlyCashFlows();
        requireDateTimes(months);
        ValidationResult result = validationService.validate(new CashFlowFormDto(months, form.totalCapital(),
                form.totalLiability(), form.captureCapitalLiabilityInfo(), form.loanAmount(),
                form.indebtednessRatio(), null, null));
        if (!result.errors().isEmpty()) {
            List<ErrorResponse.ErrorItem> items = result.errors().stream().map(this::toItem).toList();
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ErrorResponse(items));
        }
        return ResponseEntity.ok(new ValidationOkResponse(List.of(), result.totalExpenses(), result.totalRevenues()));
    }

    private ErrorResponse.ErrorItem toItem(ValidationError error) {
        String message = messageSource.getMessage(error.code(), error.args().toArray(), error.defaultText(), Locale.ENGLISH);
        return new ErrorResponse.ErrorItem(error.code(), error.args(), null, message);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedResponse save(@RequestBody SaveRequest request) {
        require(request, "body");
        return new SavedResponse(storageService.save(request));
    }

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<CashFlowResponse> get(@PathVariable Long id) {
        return storageService.find(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/loan-details")
    public LoanDetailResponse loanDetails(@RequestBody LoanDetailRequest request) {
        require(request, "body");
        require(request.loanAmount(), "loanAmount");
        require(request.disbursementDate(), "disbursementDate");
        List<MonthlyCashFlowItem> months = request.monthlyCashFlows() == null ? List.of() : request.monthlyCashFlows();
        requireDateTimes(months);
        return new LoanDetailResponse(loanService.adjustForLoan(months, request.disbursementDate(), request.loanAmount()));
    }

    @PostMapping("/loan-account")
    public LoanAccountCashFlowDto loanAccount(@RequestBody LoanAccountRequest request) {
        require(request, "body");
        List<MonthlyCashFlowItem> months = request.monthlyCashFlows() == null ? List.of() : request.monthlyCashFlows();
        requireDateTimes(months);
        return loanService.toLoanAccountCashFlow(months, request.totalCapital(), request.totalLiability());
    }

    private static void require(Object value, String field) {
        if (value == null) {
            throw new InvalidRequestException(field, field + " is required");
        }
    }

    private static void requireDateTimes(List<MonthlyCashFlowItem> months) {
        for (int i = 0; i < months.size(); i++) {
            if (months.get(i) == null || months.get(i).dateTime() == null) {
                throw new InvalidRequestException("monthlyCashFlows[" + i + "].dateTime", "dateTime is required");
            }
        }
    }
}
