package org.mifos.cashflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.dto.CashFlowBoundary;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;

class CashFlowPeriodServiceTest {

    private final CashFlowPeriodService service = new CashFlowPeriodService(new CashFlowProperties(1, 300, 2, 2));

    private CashFlowBoundary boundary(String first, String last) {
        return service.getCashFlowBoundary(LocalDate.parse(first), LocalDate.parse(last));
    }

    @Test
    @DisplayName("TC-CF-001 兩組都回（月, 年, 月數）=（11, 2009, 3）")
    void boundarySameStartAndEnd() {
        assertThat(boundary("2009-12-31", "2009-12-31")).isEqualTo(new CashFlowBoundary(11, 2009, 3));
        assertThat(boundary("2009-12-01", "2009-12-31")).isEqualTo(new CashFlowBoundary(11, 2009, 3));
    }

    @Test
    @DisplayName("TC-CF-002 三組都回（11, 2009, 4）")
    void boundarySpanningYears() {
        assertThat(boundary("2009-12-01", "2010-01-01")).isEqualTo(new CashFlowBoundary(11, 2009, 4));
        assertThat(boundary("2009-12-01", "2010-01-31")).isEqualTo(new CashFlowBoundary(11, 2009, 4));
        assertThat(boundary("2009-12-31", "2010-01-07")).isEqualTo(new CashFlowBoundary(11, 2009, 4));
    }

    @Test
    @DisplayName("TC-CF-003 回（12, 2009, 3）；月數只看年月")
    void boundaryIgnoresTime() {
        assertThat(boundary("2010-01-15", "2010-01-15")).isEqualTo(new CashFlowBoundary(12, 2009, 3));
    }

    @Test
    @DisplayName("TC-CF-004 3 筆；第 i 筆 dateTime = 2012-12-01T01:01:01.001 加 i 個月；收入、支出、備註皆 null")
    void cashFlowForRows() {
        List<MonthlyCashFlowItem> rows = service.cashFlowFor(2012, 12, 3);
        assertThat(rows).hasSize(3);
        assertThat(rows).extracting(MonthlyCashFlowItem::dateTime).containsExactly(
                LocalDateTime.of(2012, 12, 1, 1, 1, 1, 1_000_000),
                LocalDateTime.of(2013, 1, 1, 1, 1, 1, 1_000_000),
                LocalDateTime.of(2013, 2, 1, 1, 1, 1, 1_000_000));
        assertThat(rows).allSatisfy(r -> {
            assertThat(r.revenue()).isNull();
            assertThat(r.expenses()).isNull();
            assertThat(r.notes()).isNull();
        });
    }

    @Test
    @DisplayName("TC-CF-005 筆數依序為 3、3、0、0（0 與 −1 為空清單）")
    void cashFlowForCount() {
        assertThat(service.cashFlowFor(2012, 1, 2.5)).hasSize(3);
        assertThat(service.cashFlowFor(2012, 1, 3)).hasSize(3);
        assertThat(service.cashFlowFor(2012, 1, 0)).isEmpty();
        assertThat(service.cashFlowFor(2012, 1, -1)).isEmpty();
    }
}
