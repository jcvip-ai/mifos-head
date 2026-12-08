package org.mifos.cashflow.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Converter;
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
    private Integer id;

    @Column(name = "month_year")
    @Convert(converter = IsoDateConverter.class)
    private LocalDate monthYear;

    @Column(name = "revenue")
    private BigDecimal revenue;

    @Column(name = "expenses")
    private BigDecimal expenses;

    @Column(name = "notes", length = 300)
    private String notes;

    /**
     * LocalDate 與 ISO 字串互轉：資料庫欄位仍是 date，但繞過 JDBC 以 JVM 時區換算日期，
     * 避免預設時區改變時差一天（TC-CF-047）。
     */
    @Converter
    public static class IsoDateConverter implements AttributeConverter<LocalDate, String> {
        @Override
        public String convertToDatabaseColumn(LocalDate value) {
            return value == null ? null : value.toString();
        }

        @Override
        public LocalDate convertToEntityAttribute(String value) {
            return value == null ? null : LocalDate.parse(value);
        }
    }

    public MonthlyCashFlow() {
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

    public void setId(Integer id) {
        this.id = id;
    }

    public LocalDate getMonthYear() {
        return monthYear;
    }

    public void setMonthYear(LocalDate monthYear) {
        this.monthYear = monthYear;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public void setRevenue(BigDecimal revenue) {
        this.revenue = revenue;
    }

    public BigDecimal getExpenses() {
        return expenses;
    }

    public void setExpenses(BigDecimal expenses) {
        this.expenses = expenses;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
