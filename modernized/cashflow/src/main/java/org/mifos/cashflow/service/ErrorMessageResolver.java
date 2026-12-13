package org.mifos.cashflow.service;

import java.util.Locale;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** 以預設語系訊息檔解析 message；查無才用程式內 defaultText（BR4.7）。 */
@Component
public class ErrorMessageResolver {
    private final MessageSource messageSource;

    public ErrorMessageResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String resolve(ValidationError error) {
        return messageSource.getMessage(error.code(), error.args().toArray(), error.defaultText(), Locale.ENGLISH);
    }
}
