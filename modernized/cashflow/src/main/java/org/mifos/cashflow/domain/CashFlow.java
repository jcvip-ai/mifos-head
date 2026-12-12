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
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cash_flow")
public class CashFlow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "capital", precision = 21, scale = 4)
    private BigDecimal capital;

    @Column(name = "liability", precision = 21, scale = 4)
    private BigDecimal liability;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "cash_flow_id", nullable = false)
    private List<MonthlyCashFlow> monthlyCashFlowDetails = new ArrayList<>();

    public Integer getId() {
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

    public List<MonthlyCashFlow> getMonthlyCashFlowDetails() {
        return monthlyCashFlowDetails;
    }

    public void setMonthlyCashFlowDetails(List<MonthlyCashFlow> details) {
        this.monthlyCashFlowDetails = details;
    }
}
