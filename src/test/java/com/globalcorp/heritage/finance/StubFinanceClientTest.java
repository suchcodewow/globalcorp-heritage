package com.globalcorp.heritage.finance;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.globalcorp.heritage.finance.FinanceModels.Account;
import com.globalcorp.heritage.finance.FinanceModels.AccountType;
import com.globalcorp.heritage.finance.FinanceModels.Transaction;
import com.globalcorp.heritage.finance.FinanceModels.TransferRequest;
import com.globalcorp.heritage.finance.FinanceModels.TransferResult;

class StubFinanceClientTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    private final StubFinanceClient client = new StubFinanceClient(TODAY);

    @Test
    void newUserGetsCheckingAndSavings() {
        List<Account> accounts = client.accounts("newbie");
        assertThat(accounts).extracting(Account::type).contains(AccountType.CHECKING, AccountType.SAVINGS);
        assertThat(accounts).allSatisfy(a -> assertThat(a.balance().signum()).isGreaterThanOrEqualTo(0));
    }

    @Test
    void sameUsernameGeneratesSameDataAcrossInstances() {
        StubFinanceClient other = new StubFinanceClient(TODAY);
        assertThat(other.accounts("jdoe")).isEqualTo(client.accounts("jdoe"));
        assertThat(other.transactions("jdoe", null, 10)).isEqualTo(client.transactions("jdoe", null, 10));
    }

    @Test
    void differentUsersGetDifferentData() {
        assertThat(client.accounts("alice")).isNotEqualTo(client.accounts("bob"));
    }

    @Test
    void transactionsAreNewestFirstAndRespectLimitAndFilter() {
        List<Transaction> txs = client.transactions("jdoe", null, 15);
        assertThat(txs).hasSize(15);
        for (int i = 1; i < txs.size(); i++) {
            assertThat(txs.get(i - 1).date()).isAfterOrEqualTo(txs.get(i).date());
        }
        String checking = checking("jdoe").id();
        assertThat(client.transactions("jdoe", checking, 50)).allMatch(t -> t.accountId().equals(checking));
    }

    @Test
    void transferMovesMoneyAndRecordsBothSides() {
        Account from = checking("jdoe");
        Account to = savings("jdoe");

        TransferResult result = client.transfer("jdoe", new TransferRequest(from.id(), to.id(), new BigDecimal("25.505"), "Rent"));

        assertThat(result.success()).isTrue();
        assertThat(result.confirmationId()).startsWith("TRF-");
        assertThat(checking("jdoe").balance()).isEqualByComparingTo(from.balance().subtract(new BigDecimal("25.51")));
        assertThat(savings("jdoe").balance()).isEqualByComparingTo(to.balance().add(new BigDecimal("25.51")));
        List<Transaction> latest = client.transactions("jdoe", null, 2);
        assertThat(latest).extracting(Transaction::description)
                .containsExactly("Rent from Everyday Checking", "Rent to High-Yield Savings");
    }

    @Test
    void rejectsNonPositiveAmounts() {
        TransferResult r = client.transfer("jdoe", new TransferRequest(checking("jdoe").id(), savings("jdoe").id(), BigDecimal.ZERO, null));
        assertThat(r.success()).isFalse();
    }

    @Test
    void rejectsSameAccount() {
        String id = checking("jdoe").id();
        assertThat(client.transfer("jdoe", new TransferRequest(id, id, BigDecimal.TEN, null)).success()).isFalse();
    }

    @Test
    void rejectsInsufficientFunds() {
        Account from = checking("jdoe");
        TransferResult r = client.transfer("jdoe",
                new TransferRequest(from.id(), savings("jdoe").id(), from.balance().add(BigDecimal.ONE), null));
        assertThat(r.success()).isFalse();
        assertThat(r.message()).contains("Insufficient");
        assertThat(checking("jdoe").balance()).isEqualByComparingTo(from.balance());
    }

    @Test
    void rejectsUnknownAccounts() {
        assertThat(client.transfer("jdoe", new TransferRequest("x", "y", BigDecimal.TEN, null)).success()).isFalse();
    }

    @Test
    void netWorthSubtractsCreditCardBalances() {
        List<Account> accounts = List.of(
                new Account("1", AccountType.CHECKING, "C", "", new BigDecimal("100"), "USD"),
                new Account("2", AccountType.CREDIT_CARD, "V", "", new BigDecimal("30"), "USD"));
        assertThat(FinanceController.netWorth(accounts)).isEqualByComparingTo("70");
    }

    private Account checking(String user) {
        return client.accounts(user).stream().filter(a -> a.type() == AccountType.CHECKING).findFirst().orElseThrow();
    }

    private Account savings(String user) {
        return client.accounts(user).stream().filter(a -> a.type() == AccountType.SAVINGS).findFirst().orElseThrow();
    }
}
