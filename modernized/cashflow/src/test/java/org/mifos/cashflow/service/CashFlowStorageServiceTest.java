package org.mifos.cashflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.TimeZone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.dto.CashFlowRequests.SaveRequest;
import org.mifos.cashflow.dto.CashFlowResponses.CashFlowResponse;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.util.ReflectionTestUtils;

@DataJpaTest
class CashFlowStorageServiceTest {

    @Autowired
    private CashFlowRepository repository;

    @Autowired
    private TestEntityManager em;

    private static MonthlyCashFlowItem month(LocalDateTime dt, String rev, String exp, String notes) {
        return new MonthlyCashFlowItem(dt, new BigDecimal(rev), new BigDecimal(exp), notes, null);
    }

    private static final LocalDateTime MAY_FIRST = LocalDateTime.of(2012, 5, 1, 0, 0, 0);

    @Test
    @DisplayName("TC-CF-032 回傳 10；儲存後讀回月份、收入、支出、備註與輸入一致，且 id = 回傳值")
    void saveReturnsId() {
        CashFlowRepository stub = mock(CashFlowRepository.class);
        when(stub.save(any(CashFlow.class))).thenAnswer(inv -> {
            CashFlow cf = inv.getArgument(0);
            ReflectionTestUtils.setField(cf, "id", 10L);
            return cf;
        });
        SaveRequest request = new SaveRequest(null, null, List.of(month(MAY_FIRST, "12", "13", "n")));
        assertThat(new CashFlowStorageService(stub).save(request)).isEqualTo(10L);

        CashFlowStorageService real = new CashFlowStorageService(repository);
        Long id = real.save(request);
        em.flush();
        em.clear();
        CashFlowResponse back = real.find(id).orElseThrow();
        assertThat(back.id()).isEqualTo(id);
        assertThat(back.monthlyCashFlows()).hasSize(1);
        MonthlyCashFlowItem m = back.monthlyCashFlows().get(0);
        assertThat(m.dateTime()).isEqualTo(MAY_FIRST);
        assertThat(m.revenue()).isEqualByComparingTo("12");
        assertThat(m.expenses()).isEqualByComparingTo("13");
        assertThat(m.notes()).isEqualTo("n");
    }

    @Test
    @DisplayName("TC-CF-033 totalCapital.doubleValue() = 123.0；totalLiability.doubleValue() = 456.0")
    void saveCapitalAndLiability() {
        CashFlowStorageService service = new CashFlowStorageService(repository);
        Long id = service.save(new SaveRequest(new BigDecimal("123"), new BigDecimal("456"),
                List.of(month(MAY_FIRST, "12", "13", null))));
        em.flush();
        em.clear();
        CashFlowResponse back = service.find(id).orElseThrow();
        assertThat(back.totalCapital().doubleValue()).isEqualTo(123.0);
        assertThat(back.totalLiability().doubleValue()).isEqualTo(456.0);
    }

    @Test
    @DisplayName("TC-CF-034 (a) 明細為空：儲存成功，讀回總資本與總負債皆為 null；(b) 不經驗證直接成功，讀回 −23.0 與 −1.0")
    void emptyDetailsAndNoValidation() {
        CashFlowStorageService service = new CashFlowStorageService(repository);
        Long a = service.save(new SaveRequest(new BigDecimal("123"), new BigDecimal("456"), List.of()));
        Long b = service.save(new SaveRequest(new BigDecimal("-23"), new BigDecimal("-1"),
                List.of(month(MAY_FIRST, "12", "13", null))));
        em.flush();
        em.clear();
        assertThat(a).isNotNull();
        CashFlowResponse backA = service.find(a).orElseThrow();
        assertThat(backA.totalCapital()).isNull();
        assertThat(backA.totalLiability()).isNull();
        CashFlowResponse backB = service.find(b).orElseThrow();
        assertThat(backB.totalCapital().doubleValue()).isEqualTo(-23.0);
        assertThat(backB.totalLiability().doubleValue()).isEqualTo(-1.0);
    }

    @Test
    @DisplayName("TC-CF-035 兩種時區都讀回 dateTime = 2012-05-01T00:00:00；收入 12、支出 13、備註 n")
    void monthStoredWithoutTimezoneShift() {
        TimeZone original = TimeZone.getDefault();
        CashFlowStorageService service = new CashFlowStorageService(repository);
        try {
            for (String zone : List.of("UTC", "Asia/Taipei")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                Long id = service.save(new SaveRequest(null, null,
                        List.of(month(LocalDateTime.of(2012, 5, 1, 23, 30, 0), "12", "13", "n"))));
                em.flush();
                em.clear();
                MonthlyCashFlowItem m = service.find(id).orElseThrow().monthlyCashFlows().get(0);
                assertThat(m.dateTime()).as(zone).isEqualTo(LocalDateTime.of(2012, 5, 1, 0, 0, 0));
                assertThat(m.revenue()).isEqualByComparingTo("12");
                assertThat(m.expenses()).isEqualByComparingTo("13");
                assertThat(m.notes()).isEqualTo("n");
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }
}
