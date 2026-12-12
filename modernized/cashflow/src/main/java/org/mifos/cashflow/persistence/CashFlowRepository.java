package org.mifos.cashflow.persistence;

import org.mifos.cashflow.domain.CashFlow;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CashFlowRepository extends JpaRepository<CashFlow, Integer> {
}
