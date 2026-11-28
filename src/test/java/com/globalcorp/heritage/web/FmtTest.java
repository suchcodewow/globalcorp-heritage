package com.globalcorp.heritage.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.globalcorp.heritage.finance.FinanceModels.AccountType;

class FmtTest {

    private final Fmt fmt = new Fmt();

    @Test
    void formatsMoney() {
        assertThat(fmt.money(new BigDecimal("1234.5"))).isEqualTo("$1,234.50");
        assertThat(fmt.wholeMoney(new BigDecimal("250000"))).isEqualTo("$250,000");
        assertThat(fmt.money(null)).isEmpty();
    }

    @Test
    void formatsSignedMoney() {
        assertThat(fmt.signedMoney(new BigDecimal("-45.1"))).isEqualTo("-$45.10");
        assertThat(fmt.signedMoney(new BigDecimal("12"))).isEqualTo("+$12.00");
    }

    @Test
    void formatsDatesAndLabels() {
        assertThat(fmt.date(LocalDate.of(2026, 3, 9))).isEqualTo("Mar 9, 2026");
        assertThat(fmt.label(AccountType.CREDIT_CARD)).isEqualTo("Credit card");
        assertThat(fmt.label(null)).isEmpty();
    }
}
