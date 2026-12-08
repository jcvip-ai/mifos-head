package org.mifos.cashflow.web;

import java.util.Locale;

import org.mifos.cashflow.model.ValidationError;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** 以預設語系（英文）取訊息並代入參數（BR5.1）。 */
@Component
public class ErrorMessageResolver {

    private final MessageSource messageSource;

    public ErrorMessageResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String resolve(ValidationError error) {
        Object[] formatArgs = error.args().stream().map(String::valueOf).toArray();
        return messageSource.getMessage(error.code(), formatArgs, error.defaultText(), Locale.ENGLISH);
    }
}
