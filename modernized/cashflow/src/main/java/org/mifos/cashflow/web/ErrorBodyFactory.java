package org.mifos.cashflow.web;

import java.util.List;
import java.util.Map;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

@Component
public class ErrorBodyFactory {
    public static final String REQUEST_INVALID = "cashFlow.request.invalid";
    public static final String INTERNAL_ERROR = "cashFlow.internal.error";

    public record ErrorItem(String code, List<String> args, String message) {
    }

    public record ErrorBody(List<ErrorItem> errors) {
    }

    /** 代碼 → 訊息 key。舊 cashflow_messages.properties 的 key 與代碼逐字相同，故為恆等對照。 */
    private static final Map<String, String> KEYS = Map.of(
            "CashFlowForm.monthlyCashFlows.expense", "CashFlowForm.monthlyCashFlows.expense",
            "CashFlowForm.monthlyCashFlows.revenue", "CashFlowForm.monthlyCashFlows.revenue",
            "CashFlowForm.monthlyCashFlows.notes", "CashFlowForm.monthlyCashFlows.notes",
            "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero",
            "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero",
            "cashFlowForm.totalCapital.should.not.be.empty", "cashFlowForm.totalCapital.should.not.be.empty",
            "cashFlowForm.totalCapital.should.be.greater.than.zero",
            "cashFlowForm.totalCapital.should.be.greater.than.zero",
            "cashFlowForm.totalLiability.should.not.be.empty", "cashFlowForm.totalLiability.should.not.be.empty",
            "cashFlowForm.totalLiability.should.be.non.negative",
            "cashFlowForm.totalLiability.should.be.non.negative",
            "cashFlowForm.indebtednessRatio.more.than.allowed", "cashFlowForm.indebtednessRatio.more.than.allowed");

    private final MessageSource messageSource;

    public ErrorBodyFactory(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public ErrorBody validationFailed(List<ValidationError> errors) {
        return new ErrorBody(errors.stream().map(e -> new ErrorItem(e.code(), e.args(),
                messageSource.getMessage(KEYS.getOrDefault(e.code(), e.code()), e.args().toArray(),
                        e.defaultText(), LocaleContextHolder.getLocale()))).toList());
    }

    public ErrorBody requestInvalid() {
        return single(REQUEST_INVALID);
    }

    public ErrorBody internalError() {
        return single(INTERNAL_ERROR);
    }

    private ErrorBody single(String code) {
        return new ErrorBody(List.of(new ErrorItem(code, List.of(),
                messageSource.getMessage(code, null, code, LocaleContextHolder.getLocale()))));
    }
}
