package org.mifos.cashflow.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;
import org.mifos.cashflow.web.InvalidRequestException;
import org.springframework.stereotype.Component;

@Component
public class CashFlowCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private final CashFlowProperties properties;

    public CashFlowCalculator(CashFlowProperties properties) {
        this.properties = properties;
    }

    /** Sum of (revenue - expenses) over all months whose dateTime is not after upTo; excludes loan amount. */
    public BigDecimal cumulativeCashFlow(List<MonthlyCashFlowItem> all, LocalDateTime upTo) {
        BigDecimal cumulative = BigDecimal.ZERO;
        for (MonthlyCashFlowItem item : all) {
            if (item.dateTime().compareTo(upTo) <= 0) {
                if (item.revenue() == null) {
                    throw new InvalidRequestException("revenue", "revenue is required to compute cumulative cash flow");
                }
                if (item.expenses() == null) {
                    throw new InvalidRequestException("expenses", "expenses is required to compute cumulative cash flow");
                }
                cumulative = cumulative.add(item.revenue().subtract(item.expenses()));
            }
        }
        return cumulative;
    }

    public Double indebtednessRatio(BigDecimal liability, BigDecimal loan, BigDecimal capital) {
        return liability.add(loan).multiply(HUNDRED)
                .divide(capital, properties.indebtednessRatioScale(), RoundingMode.HALF_EVEN).doubleValue();
    }

    public BigDecimal repaymentCapacity(BigDecimal totalRevenues, BigDecimal totalExpenses, BigDecimal loanAmount,
                                        BigDecimal totalInstallmentPerPeriod) {
        return totalRevenues.subtract(totalExpenses).add(loanAmount).multiply(HUNDRED)
                .divide(totalInstallmentPerPeriod, properties.repaymentCapacityScale(), RoundingMode.HALF_UP);
    }

    public BigDecimal totalBalance(BigDecimal totalRevenues, BigDecimal totalExpenses) {
        return totalRevenues.subtract(totalExpenses);
    }
}
