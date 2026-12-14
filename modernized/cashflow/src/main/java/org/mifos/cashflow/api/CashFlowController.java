package org.mifos.cashflow.api;

import jakarta.validation.Valid;
import java.util.List;
import org.mifos.cashflow.api.dto.BoundaryRequest;
import org.mifos.cashflow.api.dto.CashFlowFormRequest;
import org.mifos.cashflow.api.dto.FormFromDatesRequest;
import org.mifos.cashflow.api.dto.MonthlyDetailsRequest;
import org.mifos.cashflow.api.dto.MonthsRequest;
import org.mifos.cashflow.api.dto.MonthsResponse;
import org.mifos.cashflow.api.dto.PrepareFormRequest;
import org.mifos.cashflow.api.dto.RepaymentCapacityRequest;
import org.mifos.cashflow.api.dto.RepaymentCapacityResponse;
import org.mifos.cashflow.api.dto.StrictGroup;
import org.mifos.cashflow.api.dto.ValidateResponse;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowFormData;
import org.mifos.cashflow.model.MonthlyDetail;
import org.mifos.cashflow.model.TransformResult;
import org.mifos.cashflow.model.ValidationResult;
import org.mifos.cashflow.service.CashFlowCalculationService;
import org.mifos.cashflow.service.CashFlowValidationService;
import org.mifos.cashflow.service.ValidationFailedException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST replacement of org.mifos.platform.cashflow.ui.controller.CashFlowController (Web Flow). */
@RestController
@RequestMapping("/cashflow")
public class CashFlowController {

    private final CashFlowCalculationService calculation;
    private final CashFlowValidationService validation;
    private final RequestMapper mapper;

    public CashFlowController(CashFlowCalculationService calculation, CashFlowValidationService validation,
                              RequestMapper mapper) {
        this.calculation = calculation;
        this.validation = validation;
        this.mapper = mapper;
    }

    @PostMapping("/boundary")
    public CashFlowBoundary boundary(@Valid @RequestBody BoundaryRequest r) {
        return calculation.boundary(r.firstDueDate(), r.lastDueDate());
    }

    @PostMapping("/months")
    public MonthsResponse months(@Valid @RequestBody MonthsRequest r) {
        return new MonthsResponse(calculation.monthsFor(r.startYear(), r.startMonth(), r.numberOfMonths()).monthlyCashFlows());
    }

    @PostMapping("/forms/from-dto")
    public CashFlowFormData formFromDates(@Valid @RequestBody FormFromDatesRequest r) {
        return calculation.formFromDates(r.firstDueDate(), r.lastDueDate(),
                Boolean.TRUE.equals(r.captureCapitalLiabilityInfo()), r.loanAmount(), r.indebtednessRatio());
    }

    @PostMapping("/forms/prepare")
    public CashFlowFormData prepare(@Valid @RequestBody PrepareFormRequest r) {
        return calculation.prepareForm(r.startYear(), r.startMonth(), r.noOfMonths(),
                Boolean.TRUE.equals(r.captureCapitalLiabilityInfo()), r.loanAmount(), r.indebtednessRatio());
    }

    @PostMapping("/validate")
    public ValidateResponse validate(@Valid @RequestBody CashFlowFormRequest r) {
        ValidationResult result = validation.validate(mapper.toForm(r));
        if (result.hasErrors()) {
            throw new ValidationFailedException(result.errors());
        }
        return new ValidateResponse(result.totalRevenues(), result.totalExpenses());
    }

    @PostMapping("/monthly-details")
    public List<MonthlyDetail> monthlyDetails(@Validated(StrictGroup.class) @RequestBody MonthlyDetailsRequest r) {
        return calculation.adjustForDisbursement(mapper.toData(r.cashFlowDetail()), r.disbursementDate(), r.loanAmount());
    }

    @PostMapping("/transform")
    public TransformResult transform(@Validated(StrictGroup.class) @RequestBody CashFlowFormRequest r) {
        return calculation.transform(mapper.toData(r.cashFlowDetail()));
    }

    @PostMapping("/repayment-capacity")
    public RepaymentCapacityResponse repaymentCapacity(@Valid @RequestBody RepaymentCapacityRequest r) {
        return new RepaymentCapacityResponse(calculation.repaymentCapacity(
                r.totalRevenues(), r.totalExpenses(), r.loanAmount(), r.totalInstallmentAmount()));
    }
}
