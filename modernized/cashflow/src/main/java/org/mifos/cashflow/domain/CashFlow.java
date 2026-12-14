package org.mifos.cashflow.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Legacy: cashflow/src/main/resources/org/mifos/platform/cashflow/domain/CashFlow.hbm.xml:6-16 */
@Entity
@Table(name = "cash_flow")
public class CashFlow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "capital")
    private BigDecimal capital;

    @Column(name = "liability")
    private BigDecimal liability;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "cash_flow_id", nullable = false)
    @OrderBy("id")
    private List<MonthlyCashFlow> monthlyCashFlows = new ArrayList<>();

    protected CashFlow() {
    }

    public CashFlow(BigDecimal capital, BigDecimal liability) {
        this.capital = capital;
        this.liability = liability;
    }

    public void add(MonthlyCashFlow monthlyCashFlow) {
        monthlyCashFlows.add(monthlyCashFlow);
    }

    public Integer getId() {
        return id;
    }

    public BigDecimal getCapital() {
        return capital;
    }

    public BigDecimal getLiability() {
        return liability;
    }

    public List<MonthlyCashFlow> getMonthlyCashFlows() {
        return monthlyCashFlows;
    }
}
