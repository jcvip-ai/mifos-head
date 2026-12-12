package org.mifos.cashflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The only configurable item: upper bound of months a single request may expand to (BR1.6). */
@ConfigurationProperties(prefix = "cashflow")
public class CashFlowProperties {
    private int maxMonths = 600;

    public int getMaxMonths() {
        return maxMonths;
    }

    public void setMaxMonths(int maxMonths) {
        this.maxMonths = maxMonths;
    }
}
