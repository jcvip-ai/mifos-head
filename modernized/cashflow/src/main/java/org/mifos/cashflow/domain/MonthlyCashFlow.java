package org.mifos.cashflow.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "monthly_cash_flow_details")
public class MonthlyCashFlow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "month_year")
    private LocalDate monthYear;

    @Column(name = "revenue", precision = 21, scale = 4)
    private BigDecimal revenue;

    @Column(name = "expenses", precision = 21, scale = 4)
    private BigDecimal expenses;

    @Column(name = "notes", length = 300)
    private String notes;

    protected MonthlyCashFlow() {
    }

    public MonthlyCashFlow(LocalDate monthYear, BigDecimal revenue, BigDecimal expenses, String notes) {
        this.monthYear = monthYear;
        this.revenue = revenue;
        this.expenses = expenses;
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

    public BigDecimal getExpenses() {
        return expenses;
    }

    public String getNotes() {
        return notes;
    }
}
