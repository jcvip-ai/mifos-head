package org.mifos.cashflow.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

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
    private List<MonthlyCashFlow> monthlyCashFlows = new ArrayList<>();

    public CashFlow() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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

    public List<MonthlyCashFlow> getMonthlyCashFlows() {
        return monthlyCashFlows;
    }

    public void setMonthlyCashFlows(List<MonthlyCashFlow> monthlyCashFlows) {
        this.monthlyCashFlows = monthlyCashFlows;
    }
}
