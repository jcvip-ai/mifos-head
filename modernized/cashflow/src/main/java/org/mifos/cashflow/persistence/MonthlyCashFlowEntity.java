package org.mifos.cashflow.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "monthly_cash_flow_details")
public class MonthlyCashFlowEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "month_year")
    private LocalDate month;

    @Column(name = "revenue", precision = 21, scale = 4)
    private BigDecimal revenue;

    @Column(name = "expenses", precision = 21, scale = 4)
    private BigDecimal expense;

    @Column(name = "notes", length = 300)
    private String notes;

    protected MonthlyCashFlowEntity() {
    }

    public MonthlyCashFlowEntity(LocalDate month, BigDecimal revenue, BigDecimal expense, String notes) {
        this.month = month;
        this.revenue = revenue;
        this.expense = expense;
        this.notes = notes;
    }

    public Long getId() { return id; }
    public LocalDate getMonth() { return month; }
    public BigDecimal getRevenue() { return revenue; }
    public BigDecimal getExpense() { return expense; }
    public String getNotes() { return notes; }
}
