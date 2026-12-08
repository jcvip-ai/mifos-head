package org.mifos.cashflow.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CashFlowRepository extends JpaRepository<CashFlowEntity, Long> {
}
