package com.globalcorp.heritage.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.globalcorp.heritage.finance.FinanceClient;
import com.globalcorp.heritage.finance.HttpFinanceClient;
import com.globalcorp.heritage.insurance.HttpInsuranceClient;
import com.globalcorp.heritage.insurance.InsuranceClient;
import com.globalcorp.heritage.retail.HttpRetailClient;
import com.globalcorp.heritage.retail.RetailClient;

/**
 * Boots the real application context with every backend in http mode. Guards against
 * wiring regressions (e.g. a missing RestClient.Builder) that unit tests can't see.
 */
@SpringBootTest(properties = {
        "globalcorp.services.finance.mode=http",
        "globalcorp.services.insurance.mode=http",
        "globalcorp.services.retail.mode=http",
})
class HttpModeContextTest {

    @Autowired
    FinanceClient finance;

    @Autowired
    InsuranceClient insurance;

    @Autowired
    RetailClient retail;

    @Test
    void httpClientsAreWiredInsteadOfStubs() {
        assertThat(finance).isInstanceOf(HttpFinanceClient.class);
        assertThat(insurance).isInstanceOf(HttpInsuranceClient.class);
        assertThat(retail).isInstanceOf(HttpRetailClient.class);
    }
}
