package org.mifos.cashflow.web;

import java.util.List;
import java.util.Map;
import org.mifos.cashflow.model.ValidationError;
import org.mifos.cashflow.web.CashFlowDtos.ErrorBody;
import org.mifos.cashflow.web.CashFlowDtos.ErrorItem;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/** 以 MessageSource 把錯誤代碼轉成已代入參數的 message（BR6.1）。 */
@Component
public class ErrorBodyFactory {

    public static final String REQUEST_INVALID = "cashFlow.request.invalid";
    public static final String INTERNAL_ERROR = "cashFlow.internal.error";

    /**
     * 代碼 → 訊息檔 key。已查證舊 cashflow_messages.properties:10-18 的 key 與錯誤代碼逐字相同，
     * 所以對照表為恆等；仍明列以免代碼與 key 日後分歧而退回 defaultText。
     */
    private static final Map<String, String> KEYS = Map.ofEntries(
            Map.entry("CashFlowForm.monthlyCashFlows.expense", "CashFlowForm.monthlyCashFlows.expense"),
            Map.entry("CashFlowForm.monthlyCashFlows.revenue", "CashFlowForm.monthlyCashFlows.revenue"),
            Map.entry("CashFlowForm.monthlyCashFlows.notes", "CashFlowForm.monthlyCashFlows.notes"),
            Map.entry("cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero",
                    "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero"),
            Map.entry("cashFlowForm.totalCapital.should.not.be.empty", "cashFlowForm.totalCapital.should.not.be.empty"),
            Map.entry("cashFlowForm.totalCapital.should.be.greater.than.zero",
                    "cashFlowForm.totalCapital.should.be.greater.than.zero"),
            Map.entry("cashFlowForm.totalLiability.should.not.be.empty", "cashFlowForm.totalLiability.should.not.be.empty"),
            Map.entry("cashFlowForm.totalLiability.should.be.non.negative",
                    "cashFlowForm.totalLiability.should.be.non.negative"),
            Map.entry("cashFlowForm.indebtednessRatio.more.than.allowed",
                    "cashFlowForm.indebtednessRatio.more.than.allowed"),
            Map.entry(REQUEST_INVALID, REQUEST_INVALID),
            Map.entry(INTERNAL_ERROR, INTERNAL_ERROR));

    private final MessageSource messageSource;

    public ErrorBodyFactory(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public ErrorBody validation(List<ValidationError> errors) {
        return new ErrorBody(errors.stream().map(e -> item(e.code(), e.args(), e.defaultText())).toList());
    }

    public ErrorBody requestInvalid() {
        return single(REQUEST_INVALID);
    }

    public ErrorBody internalError() {
        return single(INTERNAL_ERROR);
    }

    private ErrorBody single(String code) {
        return new ErrorBody(List.of(item(code, List.of(), code)));
    }

    private ErrorItem item(String code, List<String> args, String defaultText) {
        String key = KEYS.getOrDefault(code, code);
        String message = messageSource.getMessage(key, args.toArray(), defaultText, LocaleContextHolder.getLocale());
        return new ErrorItem(code, args, message);
    }
}
