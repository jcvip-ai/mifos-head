package org.mifos.cashflow.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Only configurable rule value: the maximum number of months (BR1.2, BR12.1). A value below 1 fails startup. */
@Validated
@ConfigurationProperties("cashflow")
public class CashFlowProperties {

    @Min(1)
    private int maxMonths = 600;

    public int getMaxMonths() {
        return maxMonths;
    }

    public void setMaxMonths(int maxMonths) {
        this.maxMonths = maxMonths;
    }
}
