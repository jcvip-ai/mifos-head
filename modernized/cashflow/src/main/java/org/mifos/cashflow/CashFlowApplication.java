package org.mifos.cashflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** 取代舊 cashflow/src/main/resources/META-INF/spring/CashFlowContext.xml 的啟動類別。 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CashFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(CashFlowApplication.class, args);
    }
}
