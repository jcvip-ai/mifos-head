package org.mifos.cashflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.mifos.cashflow.config.CashFlowProperties;

@SpringBootApplication
@EnableConfigurationProperties(CashFlowProperties.class)
public class CashFlowApplication {
    public static void main(String[] args) {
        SpringApplication.run(CashFlowApplication.class, args);
    }
}
