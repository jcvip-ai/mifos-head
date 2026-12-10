package org.mifos.cashflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** 唯一可設定項：展開月份數上限（CHG-6）。 */
@ConfigurationProperties(prefix = "cashflow")
public record CashFlowProperties(@DefaultValue("600") int maxMonths) {
}
