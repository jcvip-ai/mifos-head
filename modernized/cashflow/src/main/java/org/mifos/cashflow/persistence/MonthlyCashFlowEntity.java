package org.mifos.cashflow.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Converter;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/** 舊 MonthlyCashFlow.hbm.xml:6-14 的 monthly_cash_flow_details 表；month_year 改為 LocalDate。 */
@Entity
@Table(name = "monthly_cash_flow_details")
public class MonthlyCashFlowEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "month_year")
    @Convert(converter = IsoDateConverter.class)
    private LocalDate monthYear;

    @Column(name = "revenue", precision = 21, scale = 4)
    private BigDecimal revenue;

    @Column(name = "expenses", precision = 21, scale = 4)
    private BigDecimal expense;

    @Column(name = "notes", length = 300)
    private String notes;

    public Long getId() {
        return id;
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

    public BigDecimal getExpense() {
        return expense;
    }

    public void setExpense(BigDecimal expense) {
        this.expense = expense;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    /**
     * 以 ISO 日期字串（yyyy-MM-dd）與 DATE 欄位互轉，完全不經過 JVM 時區（BR5.2、TC-CF-051）。
     * 直接綁 LocalDate 時，JDBC 驅動的 session 時區與 JVM 預設時區不同會讓日期差一天。
     */
    @Converter
    public static class IsoDateConverter implements AttributeConverter<LocalDate, String> {
        @Override
        public String convertToDatabaseColumn(LocalDate attribute) {
            return attribute == null ? null : attribute.toString();
        }

        @Override
        public LocalDate convertToEntityAttribute(String dbData) {
            return dbData == null ? null : LocalDate.parse(dbData);
        }
    }
}
