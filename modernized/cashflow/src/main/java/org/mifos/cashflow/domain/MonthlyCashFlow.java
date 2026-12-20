package org.mifos.cashflow.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "monthly_cash_flow_details")
public class MonthlyCashFlow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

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

    public Long getId() {
        return id;
    }

    public LocalDate getMonthYear() {
        return monthYear;
    }

    public LocalDateTime getDateTime() {
        return monthYear.atStartOfDay();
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
