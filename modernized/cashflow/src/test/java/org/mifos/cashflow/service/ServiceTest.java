package org.mifos.cashflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.model.MonthlyCashFlowForm;

/** CashFlowService 單元測試（不依賴 web、不需資料庫）。 */
class ServiceTest {

    private final CashFlowService service = new CashFlowService(new CashFlowProperties(), null);

    @Test
    @DisplayName("TC-CF-007 cashFlowFor 展開 3 個月")
    void tc007() {
        List<MonthlyCashFlowForm> months = service.cashFlowFor(2012, 12, 3);
        assertThat(months).hasSize(3);
        for (int i = 0; i < 3; i++) {
            assertThat(months.get(i).month()).isEqualTo(LocalDate.of(2012, 12, 1).plusMonths(i));
            assertThat(months.get(i).revenue()).isNull();
            assertThat(months.get(i).expense()).isNull();
            assertThat(months.get(i).notes()).isNull();
        }
    }

    @Test
    @DisplayName("TC-CF-009 月數為 0 或負數得空清單")
    void tc009() {
        assertThat(service.cashFlowFor(2012, 12, 0)).isEmpty();
        assertThat(service.cashFlowFor(2012, 12, -1)).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-010 月數 2.5 產生 3 筆")
    void tc010() {
        List<MonthlyCashFlowForm> months = service.cashFlowFor(2012, 12, 2.5);
        assertThat(months).extracting(MonthlyCashFlowForm::month)
                .containsExactly(LocalDate.of(2012, 12, 1), LocalDate.of(2013, 1, 1), LocalDate.of(2013, 2, 1));
    }
}
