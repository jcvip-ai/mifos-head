package org.mifos.cashflow.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FormTest {

    @ParameterizedTest(name = "[{index}] flag={0} loan={1} ratio={2} nullDetails={3} -> {4}")
    @DisplayName("TC-CF-026 是否做負債比驗證")
    @CsvSource({
        "true,123,,false,false",
        "true,123,0,false,false",
        "true,,123,false,false",
        "true,123,123,true,false",
        "false,123,123,false,false",
        "true,123,123,false,true"})
    void tc026(boolean flag, BigDecimal loan, BigDecimal ratio, boolean nullDetails, boolean expected) {
        CashFlowForm form = new CashFlowForm(nullDetails ? null : List.of(), flag, loan, ratio,
                BigDecimal.TEN, BigDecimal.TEN);
        assertThat(form.shouldValidateIndebtednessRate()).isEqualTo(expected);
    }

    @Test
    @DisplayName("TC-CF-038 getMonthlyCashFlows 回傳明細且順序不變")
    void tc038() {
        MonthlyCashFlowForm a = new MonthlyCashFlowForm(LocalDate.of(2012, 12, 1), new BigDecimal("12"), new BigDecimal("12"), null);
        MonthlyCashFlowForm b = new MonthlyCashFlowForm(LocalDate.of(2013, 1, 1), new BigDecimal("23"), new BigDecimal("34"), null);
        CashFlowForm form = new CashFlowForm(List.of(a, b), false, null, null, null, null);
        List<MonthlyCashFlowForm> months = form.getMonthlyCashFlows();
        assertThat(months).hasSize(2);
        assertThat(months.get(0).revenue()).isEqualByComparingTo("12");
        assertThat(months.get(0).expense()).isEqualByComparingTo("12");
        assertThat(months.get(1).revenue()).isEqualByComparingTo("23");
        assertThat(months.get(1).expense()).isEqualByComparingTo("34");
    }
}
