package org.mifos.cashflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.TimeZone;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.model.CashFlowBoundary;
import org.mifos.cashflow.model.CashFlowDetail;
import org.mifos.cashflow.model.MonthlyCashFlowDetail;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class CashFlowServiceTest {

    private final CashFlowService service = new CashFlowService(null);

    private CashFlowBoundary b(String first, String last) {
        return service.boundary(LocalDate.parse(first), LocalDate.parse(last));
    }

    private void assertBoundary(CashFlowBoundary actual, int month, int year, int months) {
        assertThat(actual).isEqualTo(new CashFlowBoundary(month, year, months));
    }

    @Test
    @DisplayName("TC-CF-001 第一期與最後一期同為 2009-12-31 → 11/2009/3")
    void boundarySame() {
        assertBoundary(b("2009-12-31", "2009-12-31"), 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-002 2009-12-01 到 2009-12-31 → 11/2009/3")
    void boundaryExtreme() {
        assertBoundary(b("2009-12-01", "2009-12-31"), 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-003 2009-12-01 到 2010-01-01 → 11/2009/4")
    void boundaryMultiYr() {
        assertBoundary(b("2009-12-01", "2010-01-01"), 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-004 2009-12-01 到 2010-01-31 → 11/2009/4")
    void boundaryMultiYrExt() {
        assertBoundary(b("2009-12-01", "2010-01-31"), 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-005 2009-12-31 到 2010-01-07 → 11/2009/4")
    void boundaryMiddle() {
        assertBoundary(b("2009-12-31", "2010-01-07"), 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-006 跨年與閏年：(a) 2010-01-15 (b) 2012-03-31")
    void boundaryLeap() {
        assertBoundary(b("2010-01-15", "2010-01-15"), 12, 2009, 3);
        assertBoundary(b("2012-03-31", "2012-03-31"), 2, 2012, 3);
    }

    @Test
    @DisplayName("TC-CF-007 邊界與時區無關")
    void boundaryTimeZone() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            assertBoundary(b("2009-12-31", "2010-01-07"), 11, 2009, 4);
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"));
            assertBoundary(b("2009-12-31", "2010-01-07"), 11, 2009, 4);
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    @DisplayName("TC-CF-008 (2012,12,3) 產生 3 筆月表")
    void cashFlowFor3() {
        List<MonthlyCashFlowDetail> months = service.cashFlowFor(2012, 12, 3);
        assertThat(months).extracting(MonthlyCashFlowDetail::dateTime).containsExactly(
                LocalDateTime.parse("2012-12-01T01:01:01.001"),
                LocalDateTime.parse("2013-01-01T01:01:01.001"),
                LocalDateTime.parse("2013-02-01T01:01:01.001"));
        assertThat(months).allSatisfy(m -> {
            assertThat(m.revenue()).isNull();
            assertThat(m.expense()).isNull();
            assertThat(m.notes()).isNull();
        });
    }

    @Test
    @DisplayName("TC-CF-009 小數月數 2.5、3.01、3.0 → 3、4、3 筆")
    void fractional() {
        assertThat(service.cashFlowFor(2012, 12, 2.5)).hasSize(3);
        assertThat(service.cashFlowFor(2012, 12, 3.01)).hasSize(4);
        assertThat(service.cashFlowFor(2012, 12, 3.0)).hasSize(3);
    }

    @Test
    @DisplayName("TC-CF-010 月數 0、-1、0.1 → 0、0、1 筆")
    void zeroNegative() {
        assertThat(service.cashFlowFor(2012, 12, 0)).isEmpty();
        assertThat(service.cashFlowFor(2012, 12, -1)).isEmpty();
        assertThat(service.cashFlowFor(2012, 12, 0.1)).hasSize(1);
    }

    @Test
    @DisplayName("TC-CF-044 儲存庫回傳 10；實體內容正確")
    void saveMaps() {
        CashFlowRepository repository = mock(CashFlowRepository.class);
        when(repository.save(any(CashFlow.class))).thenAnswer(inv -> {
            CashFlow entity = inv.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", 10);
            return entity;
        });
        CashFlowService svc = new CashFlowService(repository);
        CashFlowDetail detail = new CashFlowDetail(new BigDecimal("100.21"), new BigDecimal("200.5"),
                List.of(new MonthlyCashFlowDetail(LocalDateTime.parse("2012-12-01T01:01:01.001"),
                        new BigDecimal("1"), new BigDecimal("2"), "n")));

        Integer id = svc.save(detail);

        assertThat(id).isEqualTo(10);
        ArgumentCaptor<CashFlow> captor = ArgumentCaptor.forClass(CashFlow.class);
        verify(repository).save(captor.capture());
        CashFlow saved = captor.getValue();
        assertThat(saved.getCapital()).isEqualByComparingTo("100.21");
        assertThat(saved.getLiability()).isEqualByComparingTo("200.5");
        assertThat(saved.getMonthlyCashFlows()).hasSize(1);
    }
}
