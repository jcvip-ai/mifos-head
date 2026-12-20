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

@Entity
@Table(name = "cash_flow")
public class CashFlow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "capital", precision = 21, scale = 4)
    private BigDecimal totalCapital;

    @Column(name = "liability", precision = 21, scale = 4)
    private BigDecimal totalLiability;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "cash_flow_id", nullable = false)
    @OrderBy("id")
    private List<MonthlyCashFlow> monthlyCashFlows = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public BigDecimal getTotalCapital() {
        return totalCapital;
    }

    public void setTotalCapital(BigDecimal totalCapital) {
        this.totalCapital = totalCapital;
    }

    public BigDecimal getTotalLiability() {
        return totalLiability;
    }

    public void setTotalLiability(BigDecimal totalLiability) {
        this.totalLiability = totalLiability;
    }

    public List<MonthlyCashFlow> getMonthlyCashFlows() {
        return monthlyCashFlows;
    }

    public void add(MonthlyCashFlow monthlyCashFlow) {
        monthlyCashFlows.add(monthlyCashFlow);
    }
}
