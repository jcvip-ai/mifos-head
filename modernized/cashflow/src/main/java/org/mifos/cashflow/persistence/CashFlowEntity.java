package org.mifos.cashflow.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 舊 CashFlow.hbm.xml:6-16 的 cash_flow 表。 */
@Entity
@Table(name = "cash_flow")
public class CashFlowEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "capital", precision = 21, scale = 4)
    private BigDecimal capital;

    @Column(name = "liability", precision = 21, scale = 4)
    private BigDecimal liability;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "cash_flow_id", nullable = false)
    private List<MonthlyCashFlowEntity> monthlyCashFlows = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public BigDecimal getCapital() {
        return capital;
    }

    public void setCapital(BigDecimal capital) {
        this.capital = capital;
    }

    public BigDecimal getLiability() {
        return liability;
    }

    public void setLiability(BigDecimal liability) {
        this.liability = liability;
    }

    public List<MonthlyCashFlowEntity> getMonthlyCashFlows() {
        return monthlyCashFlows;
    }
}
