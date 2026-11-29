package com.globalcorp.heritage.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import com.globalcorp.heritage.auth.CurrentUser;
import com.globalcorp.heritage.finance.FinanceClient;
import com.globalcorp.heritage.finance.FinanceModels.Account;
import com.globalcorp.heritage.finance.FinanceModels.AccountType;
import com.globalcorp.heritage.insurance.InsuranceClient;
import com.globalcorp.heritage.retail.RetailClient;

@SpringBootTest
@AutoConfigureMockMvc
class WebFlowTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    FinanceClient finance;

    @Autowired
    InsuranceClient insurance;

    @Autowired
    RetailClient retail;

    MockHttpSession session;

    @BeforeEach
    void signIn() throws Exception {
        session = new MockHttpSession();
        session = (MockHttpSession) mvc.perform(post("/login").session(session).param("username", "WebTester").param("password", "ignored"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn().getRequest().getSession();
    }

    @Test
    void anonymousUsersAreSentToLogin() throws Exception {
        mvc.perform(get("/finance")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
    }

    @Test
    void anonymousHtmxRequestsGetHxRedirect() throws Exception {
        mvc.perform(post("/finance/transfer").header("HX-Request", "true"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("HX-Redirect", "/login"));
    }

    @Test
    void loginPageRenders() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Welcome back")))
                .andExpect(content().string(containsString("data-gc-theme=\"heritage\"")));
    }

    @Test
    void loginNormalizesUsername() {
        CurrentUser user = CurrentUser.from(session);
        org.assertj.core.api.Assertions.assertThat(user.username()).isEqualTo("webtester");
    }

    @Test
    void invalidUsernameShowsError() throws Exception {
        mvc.perform(post("/login").param("username", "bad name!"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Enter a username")));
        mvc.perform(post("/login").param("username", "   "))
                .andExpect(content().string(containsString("Enter a username")));
    }

    @Test
    void signedInUserVisitingLoginGoesHome() throws Exception {
        mvc.perform(get("/login").session(session)).andExpect(redirectedUrl("/"));
    }

    @Test
    void dashboardShowsAllThreeAreas() throws Exception {
        mvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cash available")))
                .andExpect(content().string(containsString("Finance")))
                .andExpect(content().string(containsString("Insurance")))
                .andExpect(content().string(containsString("Retail")));
    }

    @Test
    void financePageListsAccounts() throws Exception {
        mvc.perform(get("/finance").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Everyday Checking")))
                .andExpect(content().string(containsString("Transfer money")));
    }

    @Test
    void transferReturnsFragmentAndTriggersLedgerRefresh() throws Exception {
        Account checking = account(AccountType.CHECKING);
        Account savings = account(AccountType.SAVINGS);
        mvc.perform(post("/finance/transfer").session(session).header("HX-Request", "true")
                        .param("fromAccountId", checking.id()).param("toAccountId", savings.id()).param("amount", "1.00"))
                .andExpect(status().isOk())
                .andExpect(header().string("HX-Trigger", "ledgerChanged"))
                .andExpect(content().string(containsString("id=\"finance-summary\"")))
                .andExpect(content().string(containsString("Transferred $1.00")))
                .andExpect(content().string(not(containsString("<html"))));
    }

    @Test
    void failedTransferDoesNotTriggerRefresh() throws Exception {
        Account checking = account(AccountType.CHECKING);
        mvc.perform(post("/finance/transfer").session(session)
                        .param("fromAccountId", checking.id()).param("toAccountId", checking.id()).param("amount", "1"))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("HX-Trigger"))
                .andExpect(content().string(containsString("Choose two different accounts")));
    }

    @Test
    void ledgerFragmentRenders() throws Exception {
        mvc.perform(get("/finance/transactions").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"ledger\"")));
    }

    @Test
    void insurancePageAndClaimFiling() throws Exception {
        mvc.perform(get("/insurance").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Your coverage")));

        String policyId = insurance.policies("webtester").get(0).id();
        mvc.perform(post("/insurance/claims").session(session)
                        .param("policyId", policyId).param("description", "Hail damage").param("amount", "1200"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("submitted")))
                .andExpect(content().string(containsString("Hail damage")));
    }

    @Test
    void retailPagesAndPurchase() throws Exception {
        mvc.perform(get("/retail").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Order history")));

        mvc.perform(post("/retail/buy").session(session).param("sku", "GC-4001"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("placed")));

        String orderId = retail.orders("webtester").get(0).id();
        mvc.perform(get("/retail/orders/" + orderId).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Buy it again")));
    }

    @Test
    void reorderCreatesNewOrder() throws Exception {
        String orderId = retail.orders("webtester").get(0).id();
        mvc.perform(post("/retail/orders/" + orderId + "/reorder").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/retail/orders/" + retail.orders("webtester").get(0).id() + "?placed"));
    }

    @Test
    void unknownOrderIs404() throws Exception {
        mvc.perform(get("/retail/orders/nope").session(session)).andExpect(status().isNotFound());
    }

    @Test
    void appearanceSwitchesThemeForSession() throws Exception {
        mvc.perform(get("/settings/appearance").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Horizon")));

        mvc.perform(post("/settings/appearance").session(session).param("theme", "midnight").param("fonts", "humanist"))
                .andExpect(redirectedUrl("/settings/appearance"));

        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("data-gc-theme=\"midnight\"")))
                .andExpect(content().string(containsString("data-bs-theme=\"dark\"")))
                .andExpect(content().string(containsString("/themes/midnight.css")))
                .andExpect(content().string(containsString("Merriweather")));
    }

    @Test
    void appearanceIgnoresUnknownTheme() throws Exception {
        mvc.perform(post("/settings/appearance").session(session).param("theme", "../../etc/passwd"));
        mvc.perform(get("/").session(session)).andExpect(content().string(containsString("data-gc-theme=\"heritage\"")));
    }

    @Test
    void appearanceSurvivesSwitchingPersonas() throws Exception {
        mvc.perform(post("/settings/appearance").session(session).param("theme", "horizon"));

        MockHttpSession afterLogout = (MockHttpSession) mvc.perform(post("/logout").session(session))
                .andReturn().getRequest().getSession();
        mvc.perform(get("/login").session(afterLogout))
                .andExpect(content().string(containsString("data-gc-theme=\"horizon\"")));

        MockHttpSession nextPersona = (MockHttpSession) mvc.perform(post("/login").session(afterLogout).param("username", "persona2"))
                .andReturn().getRequest().getSession();
        mvc.perform(get("/").session(nextPersona))
                .andExpect(content().string(containsString("data-gc-theme=\"horizon\"")));
    }

    @Test
    void logoutEndsSession() throws Exception {
        MockHttpSession afterLogout = (MockHttpSession) mvc.perform(post("/logout").session(session))
                .andExpect(redirectedUrl("/login?signedOut"))
                .andReturn().getRequest().getSession();
        mvc.perform(get("/").session(afterLogout)).andExpect(redirectedUrl("/login"));
    }

    @Test
    void notFoundUsesThemedPageForBrowsers() throws Exception {
        mvc.perform(get("/does-not-exist").session(session).accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound());

        // MockMvc doesn't simulate the container's forward to /error, so render it directly with the
        // attributes Tomcat sets. This exercises ThemedErrorViewResolver and the real template.
        mvc.perform(get("/error").session(session).accept(MediaType.TEXT_HTML)
                        .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, 404)
                        .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_REQUEST_URI, "/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("We couldn&#39;t find that page")))
                .andExpect(content().string(containsString("data-gc-theme=")))
                .andExpect(content().string(containsString("</html>")));
    }

    @Test
    void serverErrorPageRendersFully() throws Exception {
        mvc.perform(get("/error").session(session).accept(MediaType.TEXT_HTML)
                        .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, 500))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(containsString("Something went wrong")))
                .andExpect(content().string(containsString("</html>")));
    }

    @Test
    void staticAssetsAndHealthArePublic() throws Exception {
        mvc.perform(get("/themes/heritage.css")).andExpect(status().isOk());
        mvc.perform(get("/css/globalcorp.css")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    private Account account(AccountType type) {
        return finance.accounts("webtester").stream().filter(a -> a.type() == type).findFirst().orElseThrow();
    }
}
