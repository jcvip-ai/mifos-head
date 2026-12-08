package org.mifos.cashflow.config;

import java.math.RoundingMode;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 取代舊 CashFlowConstants 的寫死值；欄位初始值即預設值。 */
@ConfigurationProperties("cashflow")
public class CashFlowProperties {

    private int monthsBeforeFirst = 1;
    private int monthsAfterLast = 1;
    private int maxMonths = 600;
    private Rounding indebtedness = new Rounding(2, RoundingMode.HALF_EVEN);
    private Rounding repayment = new Rounding(2, RoundingMode.HALF_UP);

    public static class Rounding {
        private int scale;
        private RoundingMode rounding;

        public Rounding() {
        }

        public Rounding(int scale, RoundingMode rounding) {
            this.scale = scale;
            this.rounding = rounding;
        }

        public int getScale() {
            return scale;
        }

        public void setScale(int scale) {
            this.scale = scale;
        }

        public RoundingMode getRounding() {
            return rounding;
        }

        public void setRounding(RoundingMode rounding) {
            this.rounding = rounding;
        }
    }

    public int getMonthsBeforeFirst() {
        return monthsBeforeFirst;
    }

    public void setMonthsBeforeFirst(int v) {
        this.monthsBeforeFirst = v;
    }

    public int getMonthsAfterLast() {
        return monthsAfterLast;
    }

    public void setMonthsAfterLast(int v) {
        this.monthsAfterLast = v;
    }

    public int getMaxMonths() {
        return maxMonths;
    }

    public void setMaxMonths(int v) {
        this.maxMonths = v;
    }

    public Rounding getIndebtedness() {
        return indebtedness;
    }

    public void setIndebtedness(Rounding v) {
        this.indebtedness = v;
    }

    public Rounding getRepayment() {
        return repayment;
    }

    public void setRepayment(Rounding v) {
        this.repayment = v;
    }
}
