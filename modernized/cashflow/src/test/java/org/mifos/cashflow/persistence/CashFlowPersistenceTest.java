package org.mifos.cashflow.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.domain.MonthlyCashFlow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase
class CashFlowPersistenceTest {

    @Autowired
    private TestEntityManager em;

    @Test @DisplayName("TC-CF-095 two months are stored and read back in order")
    void tc095() {
        CashFlow flow = new CashFlow(new BigDecimal("123"), new BigDecimal("456"));
        flow.add(new MonthlyCashFlow(LocalDate.of(2012, 5, 1), new BigDecimal("100.50"), new BigDecimal("10"), "a"));
        flow.add(new MonthlyCashFlow(LocalDate.of(2012, 6, 1), new BigDecimal("50"), new BigDecimal("0"), null));
        Integer id = em.persistAndGetId(flow, Integer.class);
        em.flush();
        em.clear();

        CashFlow loaded = em.find(CashFlow.class, id);
        assertEquals(0, new BigDecimal("123").compareTo(loaded.getCapital()));
        assertEquals(0, new BigDecimal("456").compareTo(loaded.getLiability()));
        List<MonthlyCashFlow> months = loaded.getMonthlyCashFlows();
        assertEquals(2, months.size());
        assertEquals(LocalDate.of(2012, 5, 1), months.get(0).getMonthYear());
        assertEquals(LocalDate.of(2012, 6, 1), months.get(1).getMonthYear());
        assertEquals(0, new BigDecimal("100.50").compareTo(months.get(0).getRevenue()));
        assertEquals(0, new BigDecimal("10").compareTo(months.get(0).getExpenses()));
        assertEquals("a", months.get(0).getNotes());
        assertEquals(0, BigDecimal.ZERO.compareTo(months.get(1).getExpenses()));
        @SuppressWarnings("unchecked")
        List<Object> fks = em.getEntityManager()
                .createNativeQuery("select cash_flow_id from monthly_cash_flow_details").getResultList();
        assertEquals(2, fks.size());
        fks.forEach(fk -> assertNotNull(fk));
        assertTrue(fks.stream().allMatch(fk -> ((Number) fk).intValue() == id));
    }
}
