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
    void landingPageGreetsByTheUsernameTypedAtLogin() throws Exception {
        mvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Good to see you, <span>Webtester</span>")));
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
    void retailStoreShowsProductImagesAndOpensQuickView() throws Exception {
        mvc.perform(get("/retail").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Order history")))
                .andExpect(content().string(containsString("/img/products/GC-1001.jpg")))
                .andExpect(content().string(containsString("/retail/products/GC-1001/quickview")));

        mvc.perform(get("/retail/products/GC-4001/quickview").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hardcover Notebook 3-Pack")))
                .andExpect(content().string(containsString("Add to cart")))
                .andExpect(content().string(containsString("name=\"quantity\"")))
                .andExpect(content().string(not(containsString("<html"))));

        mvc.perform(get("/retail/products/NOPE/quickview").session(session)).andExpect(status().isNotFound());
    }

    @Test
    void addingToTheCartKeepsQuantitiesAndShowsInTheNavbar() throws Exception {
        mvc.perform(post("/retail/cart/add").session(session).header("HX-Request", "true")
                        .param("sku", "GC-4001").param("quantity", "2"))
                .andExpect(status().isOk())
                .andExpect(header().string("HX-Trigger", "cartChanged"))
                .andExpect(content().string(containsString("2 × Hardcover Notebook 3-Pack added.")));
        mvc.perform(post("/retail/cart/add").session(session).header("HX-Request", "true")
                        .param("sku", "GC-4001").param("quantity", "1"))
                .andExpect(content().string(containsString("Your cart has 3 items.")));

        mvc.perform(get("/retail/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hardcover Notebook 3-Pack")))
                .andExpect(content().string(containsString("value=\"3\"")))
                .andExpect(content().string(containsString("$56.25")))
                .andExpect(content().string(containsString("gc-cart-count")));

        mvc.perform(post("/retail/cart/update").session(session).param("sku", "GC-4001").param("quantity", "5"))
                .andExpect(redirectedUrl("/retail/cart"));
        mvc.perform(get("/retail/cart").session(session)).andExpect(content().string(containsString("$93.75")));

        mvc.perform(post("/retail/cart/remove").session(session).param("sku", "GC-4001"))
                .andExpect(redirectedUrl("/retail/cart"));
        mvc.perform(get("/retail/cart").session(session)).andExpect(content().string(containsString("Your cart is empty")));
    }

    @Test
    void checkoutIsPrefilledWithAddressAndMaskedCardThenCreatesAnOrder() throws Exception {
        var profile = retail.profile("webtester");
        int before = retail.orders("webtester").size();
        mvc.perform(post("/retail/cart/add").session(session).param("sku", "GC-1002").param("quantity", "2"))
                .andExpect(redirectedUrl("/retail/cart"));

        String page = mvc.perform(get("/retail/checkout").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"" + profile.shippingAddress().line1() + "\"")))
                .andExpect(content().string(containsString("value=\"**** **** **** " + profile.card().last4() + "\"")))
                .andExpect(content().string(containsString("Place order")))
                .andExpect(content().string(containsString("value=\"" + CurrentUser.from(session).displayName() + "\"")))
                .andExpect(content().string(containsString("value=\"" + CurrentUser.from(session).displayName().toUpperCase() + "\"")))
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(page).doesNotContainPattern("\\d{4} \\d{4} \\d{4} \\d{4}");

        var a = profile.shippingAddress();
        mvc.perform(post("/retail/checkout").session(session)
                        .param("fullName", a.fullName()).param("line1", a.line1()).param("line2", a.line2())
                        .param("city", a.city()).param("state", a.state())
                        .param("postalCode", a.postalCode()).param("country", a.country()))
                .andExpect(status().is3xxRedirection());

        var orders = retail.orders("webtester");
        org.assertj.core.api.Assertions.assertThat(orders).hasSize(before + 1);
        var placed = orders.stream().filter(o -> o.items().get(0).sku().equals("GC-1002")
                && o.status() == com.globalcorp.heritage.retail.RetailModels.OrderStatus.PROCESSING).findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(placed.shippingAddress()).isEqualTo(a);

        mvc.perform(get("/retail/orders/" + placed.id()).session(session))
                .andExpect(content().string(containsString("Ships to")))
                .andExpect(content().string(containsString("Buy it again")));
        // The cart is emptied once the order is placed.
        mvc.perform(get("/retail/checkout").session(session)).andExpect(redirectedUrl("/retail/cart"));
    }

    @Test
    void checkoutWithABlankAddressKeepsTheCartAndShowsTheError() throws Exception {
        mvc.perform(post("/retail/cart/add").session(session).param("sku", "GC-1002").param("quantity", "1"));
        mvc.perform(post("/retail/checkout").session(session)
                        .param("fullName", "Pat Lee").param("line1", "").param("city", "Boise")
                        .param("state", "ID").param("postalCode", "83702").param("country", "US"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Enter a complete shipping address.")))
                .andExpect(content().string(containsString("Place order")));
        mvc.perform(get("/retail/cart").session(session)).andExpect(content().string(containsString("4K Streaming Stick")));
    }

    @Test
    void emptyCartCannotCheckOut() throws Exception {
        mvc.perform(get("/retail/checkout").session(session)).andExpect(redirectedUrl("/retail/cart"));
        mvc.perform(post("/retail/checkout").session(session).param("fullName", "x")).andExpect(redirectedUrl("/retail/cart"));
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
