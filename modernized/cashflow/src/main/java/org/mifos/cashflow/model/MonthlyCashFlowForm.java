package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;

public record MonthlyCashFlowForm(LocalDate month, BigDecimal revenue, BigDecimal expense, String notes) {

    /** 月名固定英文，不受 JVM 預設語系影響（BR5.2）。 */
    public String monthName() {
        return month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    public String yearText() {
        return Integer.toString(month.getYear());
    }
}
