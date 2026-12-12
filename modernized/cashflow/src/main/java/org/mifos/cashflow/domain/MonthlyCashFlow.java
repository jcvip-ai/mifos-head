package org.mifos.cashflow.domain;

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
public class MonthlyCashFlow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "month_year", nullable = false)
    private LocalDate monthYear;

    @Column(name = "revenue", precision = 21, scale = 4)
    private BigDecimal revenue;

    @Column(name = "expenses", precision = 21, scale = 4)
    private BigDecimal expense;

    @Column(name = "notes", length = 300)
    private String notes;

    protected MonthlyCashFlow() {
    }

    public MonthlyCashFlow(LocalDate monthYear, BigDecimal revenue, BigDecimal expense, String notes) {
        this.monthYear = monthYear;
        this.revenue = revenue;
        this.expense = expense;
        this.notes = notes;
    }

    public Integer getId() {
        return id;
    }

    public LocalDate getMonthYear() {
        return monthYear;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public BigDecimal getExpense() {
        return expense;
    }

    public String getNotes() {
        return notes;
    }
}
