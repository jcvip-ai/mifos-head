package org.mifos.cashflow.service;

import java.util.Locale;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** Resolves {@code message} from cashflow_messages.properties (default locale), falling back to the legacy default text. */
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
