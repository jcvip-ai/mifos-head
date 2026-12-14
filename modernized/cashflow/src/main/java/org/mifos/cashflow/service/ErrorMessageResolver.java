package org.mifos.cashflow.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.mifos.cashflow.api.dto.ErrorItem;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** Builds the message text; always English (Locale.ENGLISH), message files are the source of truth (BR8.1). */
@Component
public class ErrorMessageResolver {

    private static final Map<Integer, String> HTTP_DEFAULTS = Map.of(
            400, "Invalid request: {0}.",
            404, "Resource not found.",
            405, "Method not allowed.",
            415, "Unsupported media type.",
            500, "Internal server error.");

    private final MessageSource messageSource;

    public ErrorMessageResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public ErrorItem resolve(ValidationError error) {
        return item(error.code(), error.args(), error.defaultText());
    }

    public ErrorItem http(int status, Object... args) {
        return item("cashFlow.http." + status, List.of(args), HTTP_DEFAULTS.getOrDefault(status, "Error"));
    }

    private ErrorItem item(String code, List<Object> args, String defaultText) {
        String message = messageSource.getMessage(code, args.toArray(), defaultText, Locale.ENGLISH);
        return new ErrorItem(code, args, message);
    }
}
