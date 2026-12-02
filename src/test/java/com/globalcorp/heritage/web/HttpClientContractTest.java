package com.globalcorp.heritage.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.globalcorp.heritage.finance.FinanceModels.AccountType;
import com.globalcorp.heritage.finance.FinanceModels.TransferRequest;
import com.globalcorp.heritage.finance.HttpFinanceClient;
import com.globalcorp.heritage.insurance.HttpInsuranceClient;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimRequest;
import com.globalcorp.heritage.insurance.InsuranceModels.PolicyType;
import com.globalcorp.heritage.retail.HttpRetailClient;
import com.globalcorp.heritage.retail.RetailModels;
import com.globalcorp.heritage.retail.RetailModels.OrderLine;
import com.globalcorp.heritage.retail.RetailModels.OrderRequest;

/**
 * Pins the REST contract in docs/api-contracts.md. If a backend service changes its paths or
 * JSON shape, these tests show exactly what the UI expects.
 */
class HttpClientContractTest {

    private static final String BASE = "http://svc";

    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    @Test
    void financeAccounts() {
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/accounts")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"id":"a1","type":"CHECKING","name":"Everyday Checking","maskedNumber":"•••• 1234",
                          "balance":1520.75,"currency":"USD"}]""", MediaType.APPLICATION_JSON));

        var accounts = new HttpFinanceClient(builder, BASE).accounts("jdoe");

        assertThat(accounts).singleElement().satisfies(a -> {
            assertThat(a.type()).isEqualTo(AccountType.CHECKING);
            assertThat(a.balance()).isEqualByComparingTo("1520.75");
        });
        server.verify();
    }

    @Test
    void financeTransactionsWithFilter() {
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/transactions?limit=5&accountId=a1"))
                .andRespond(withSuccess("""
                        [{"id":"t1","accountId":"a1","date":"2026-11-01","description":"Coffee","category":"Dining","amount":-4.5}]""",
                        MediaType.APPLICATION_JSON));

        var txs = new HttpFinanceClient(builder, BASE).transactions("jdoe", "a1", 5);

        assertThat(txs).singleElement().satisfies(t -> assertThat(t.date()).hasDayOfMonth(1));
        server.verify();
    }

    @Test
    void financeTransfer() {
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/transfers")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"fromAccountId":"a1","toAccountId":"a2","amount":10,"memo":"Rent"}"""))
                .andRespond(withSuccess("""
                        {"success":true,"message":"ok","confirmationId":"TRF-1"}""", MediaType.APPLICATION_JSON));

        var r = new HttpFinanceClient(builder, BASE).transfer("jdoe", new TransferRequest("a1", "a2", BigDecimal.TEN, "Rent"));

        assertThat(r.success()).isTrue();
        server.verify();
    }

    @Test
    void insurancePoliciesAndClaims() {
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/policies"))
                .andRespond(withSuccess("""
                        [{"id":"p1","type":"AUTO","policyNumber":"A-1","insuredItem":"2022 Subaru","monthlyPremium":99.5,
                          "coverageAmount":100000,"deductible":500,"status":"ACTIVE","effectiveDate":"2026-01-01",
                          "expirationDate":"2027-01-01"}]""", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/claims")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"policyId":"p1","description":"Hail","amount":100}"""))
                .andRespond(withSuccess("""
                        {"success":true,"message":"Claim CLM-1 submitted.","claim":null}""", MediaType.APPLICATION_JSON));

        HttpInsuranceClient client = new HttpInsuranceClient(builder, BASE);
        assertThat(client.policies("jdoe")).extracting(p -> p.type()).containsExactly(PolicyType.AUTO);
        assertThat(client.fileClaim("jdoe", new ClaimRequest("p1", "Hail", new BigDecimal("100"))).success()).isTrue();
        server.verify();
    }

    @Test
    void retailOrderOutageIsAnErrorNotEmpty() {
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/orders/x")).andRespond(withServerError());

        HttpRetailClient client = new HttpRetailClient(builder, BASE);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> client.order("jdoe", "x"))
                .isInstanceOf(org.springframework.web.client.RestClientException.class);
    }

    @Test
    void retailCatalogOrdersAndMissingOrder() {
        server.expect(requestTo(BASE + "/api/v1/products"))
                .andRespond(withSuccess("""
                        [{"sku":"GC-1","name":"Mug","category":"Home","icon":"cup-hot","price":12.0}]""", MediaType.APPLICATION_JSON));
        // The real service answers 404 with a problem+json body, which must not be parsed as an Order.
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/orders/missing")).andRespond(withResourceNotFound()
                .contentType(MediaType.valueOf("application/problem+json"))
                .body("""
                        {"type":"about:blank","title":"Order not found","status":404}"""));
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/orders")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"items":[{"sku":"GC-1","quantity":2}]}"""))
                .andRespond(withSuccess("""
                        {"success":true,"message":"placed","order":null}""", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/orders")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"items":[{"sku":"GC-1","quantity":1}],
                         "shippingAddress":{"fullName":"Pat Lee","line1":"9 Elm St","line2":"","city":"Boise",
                                            "state":"ID","postalCode":"83702","country":"US"}}"""))
                .andRespond(withSuccess("""
                        {"success":true,"message":"Order GC1 placed.","order":{"id":"o1","orderNumber":"GC1",
                         "placedDate":"2026-11-01","status":"PROCESSING",
                         "items":[{"sku":"GC-1","name":"Mug","quantity":1,"unitPrice":12.0}],"total":12.0,
                         "shippingAddress":{"fullName":"Pat Lee","line1":"9 Elm St","line2":"","city":"Boise",
                                            "state":"ID","postalCode":"83702","country":"US"}}}""", MediaType.APPLICATION_JSON));

        HttpRetailClient client = new HttpRetailClient(builder, BASE);
        assertThat(client.catalog()).extracting(p -> p.sku()).containsExactly("GC-1");
        assertThat(client.order("jdoe", "missing")).isEmpty();
        assertThat(client.placeOrder("jdoe", OrderRequest.of(List.of(new OrderLine("GC-1", 2)))).success()).isTrue();

        var shipTo = new RetailModels.Address("Pat Lee", "9 Elm St", "", "Boise", "ID", "83702", "US");
        var result = client.placeOrder("jdoe", new OrderRequest(List.of(new OrderLine("GC-1", 1)), shipTo));
        assertThat(result.order().shippingAddress()).isEqualTo(shipTo);
        server.verify();
    }

    @Test
    void retailProfile() {
        server.expect(requestTo(BASE + "/api/v1/users/jdoe/profile")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"shippingAddress":{"fullName":"Pat Lee","line1":"9 Elm St","line2":"","city":"Boise",
                                            "state":"ID","postalCode":"83702","country":"US"},
                         "card":{"brand":"VISA","last4":"4242","expMonth":9,"expYear":2029,"holderName":"PAT LEE"}}""",
                        MediaType.APPLICATION_JSON));

        var profile = new HttpRetailClient(builder, BASE).profile("jdoe");

        assertThat(profile.shippingAddress().city()).isEqualTo("Boise");
        assertThat(profile.card().maskedNumber()).isEqualTo("**** **** **** 4242");
        assertThat(profile.card().expiry()).isEqualTo("09/29");
        server.verify();
    }
}
