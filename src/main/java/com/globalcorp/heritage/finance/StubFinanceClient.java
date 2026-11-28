package com.globalcorp.heritage.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.globalcorp.heritage.finance.FinanceModels.Account;
import com.globalcorp.heritage.finance.FinanceModels.AccountType;
import com.globalcorp.heritage.finance.FinanceModels.Transaction;
import com.globalcorp.heritage.finance.FinanceModels.TransferRequest;
import com.globalcorp.heritage.finance.FinanceModels.TransferResult;
import com.globalcorp.heritage.support.Seeds;

import net.datafaker.Faker;

/**
 * In-process finance data for running the UI without globalcorp-finance. Data is generated
 * from a per-user seed on first access and then kept (and mutated by transfers) in memory.
 */
@Component
@ConditionalOnProperty(prefix = "globalcorp.services.finance", name = "mode", havingValue = "stub", matchIfMissing = true)
public class StubFinanceClient implements FinanceClient {

    private static final String[][] MERCHANTS = {
            {"Groceries", "Whole Harvest Market"}, {"Groceries", "FreshCo"}, {"Dining", "Blue Door Bistro"},
            {"Dining", "Corner Coffee"}, {"Transport", "Metro Transit"}, {"Transport", "QuickFuel"},
            {"Utilities", "City Power & Light"}, {"Utilities", "Streamline Internet"},
            {"Shopping", "Globalcorp Retail"}, {"Entertainment", "StreamBox"},
            {"Health", "Wellspring Pharmacy"}, {"Travel", "SkyHigh Airlines"},
    };

    private final Map<String, Ledger> ledgers = new ConcurrentHashMap<>();
    private final LocalDate today;

    public StubFinanceClient() {
        this(LocalDate.now());
    }

    StubFinanceClient(LocalDate today) {
        this.today = today;
    }

    @Override
    public List<Account> accounts(String username) {
        Ledger ledger = ledger(username);
        synchronized (ledger) {
            return List.copyOf(ledger.accounts);
        }
    }

    @Override
    public List<Transaction> transactions(String username, String accountId, int limit) {
        Ledger ledger = ledger(username);
        synchronized (ledger) {
            // Newest first; for the same date, the most recently recorded entry wins (stable sort
            // over the reversed insertion order), so a transfer made today is always at the top.
            return ledger.transactions.reversed().stream()
                    .filter(t -> accountId == null || accountId.equals(t.accountId()))
                    .sorted(Comparator.comparing(Transaction::date).reversed())
                    .limit(Math.max(0, limit))
                    .toList();
        }
    }

    @Override
    public TransferResult transfer(String username, TransferRequest req) {
        if (req.amount() == null || req.amount().signum() <= 0) {
            return new TransferResult(false, "Enter an amount greater than zero.", null);
        }
        if (req.fromAccountId() == null || req.fromAccountId().equals(req.toAccountId())) {
            return new TransferResult(false, "Choose two different accounts.", null);
        }
        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        Ledger ledger = ledger(username);
        synchronized (ledger) {
            int fromIdx = indexOf(ledger.accounts, req.fromAccountId());
            int toIdx = indexOf(ledger.accounts, req.toAccountId());
            if (fromIdx < 0 || toIdx < 0) {
                return new TransferResult(false, "Account not found.", null);
            }
            Account from = ledger.accounts.get(fromIdx);
            Account to = ledger.accounts.get(toIdx);
            if (!from.transferable() || !to.transferable()) {
                return new TransferResult(false, "Transfers are only available between checking and savings.", null);
            }
            if (from.balance().compareTo(amount) < 0) {
                return new TransferResult(false, "Insufficient funds in " + from.name() + ".", null);
            }
            ledger.accounts.set(fromIdx, withBalance(from, from.balance().subtract(amount)));
            ledger.accounts.set(toIdx, withBalance(to, to.balance().add(amount)));

            String memo = req.memo() == null || req.memo().isBlank() ? "Online transfer" : req.memo().trim();
            ledger.transactions.add(new Transaction(id(), from.id(), today, memo + " to " + to.name(),
                    "Transfer", amount.negate()));
            ledger.transactions.add(new Transaction(id(), to.id(), today, memo + " from " + from.name(),
                    "Transfer", amount));
            String confirmation = "TRF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            return new TransferResult(true, "Transferred $" + amount + " to " + to.name() + ".", confirmation);
        }
    }

    private Ledger ledger(String username) {
        return ledgers.computeIfAbsent(username, this::generate);
    }

    Ledger generate(String username) {
        Random random = new Random(Seeds.forUser("finance", username));
        Faker faker = new Faker(Locale.US, random);
        Ledger ledger = new Ledger();

        ledger.accounts.add(account(random, AccountType.CHECKING, "Everyday Checking", 800, 12_000));
        ledger.accounts.add(account(random, AccountType.SAVINGS, "High-Yield Savings", 2_000, 85_000));
        if (random.nextInt(100) < 75) {
            ledger.accounts.add(account(random, AccountType.CREDIT_CARD, "Globalcorp Rewards Visa", 0, 6_500));
        }
        if (random.nextInt(100) < 45) {
            ledger.accounts.add(account(random, AccountType.BROKERAGE, "Self-Directed Brokerage", 5_000, 250_000));
        }

        for (Account acct : ledger.accounts) {
            int count = acct.type() == AccountType.BROKERAGE ? 6 : 18 + random.nextInt(12);
            for (int i = 0; i < count; i++) {
                ledger.transactions.add(transaction(random, faker, acct));
            }
        }
        return ledger;
    }

    private Account account(Random random, AccountType type, String name, int min, int max) {
        BigDecimal balance = BigDecimal.valueOf(min + random.nextDouble() * (max - min)).setScale(2, RoundingMode.HALF_UP);
        String masked = "•••• " + String.format("%04d", random.nextInt(10_000));
        return new Account(new UUID(random.nextLong(), random.nextLong()).toString(), type, name, masked, balance, "USD");
    }

    private Transaction transaction(Random random, Faker faker, Account acct) {
        LocalDate date = today.minusDays(random.nextInt(60));
        String accountId = acct.id();
        UUID txId = new UUID(random.nextLong(), random.nextLong());
        return switch (acct.type()) {
            case BROKERAGE -> {
                boolean buy = random.nextBoolean();
                String ticker = faker.stock().nsdqSymbol();
                BigDecimal amt = money(random, 200, 5_000);
                yield new Transaction(txId.toString(), accountId, date,
                        (buy ? "Buy " : "Sell ") + ticker, "Investments", buy ? amt.negate() : amt);
            }
            case SAVINGS -> random.nextInt(4) == 0
                    ? new Transaction(txId.toString(), accountId, date, "Interest payment", "Interest", money(random, 2, 90))
                    : new Transaction(txId.toString(), accountId, date, "Transfer from checking", "Transfer", money(random, 50, 1_500));
            default -> {
                if (acct.type() == AccountType.CHECKING && random.nextInt(8) == 0) {
                    yield new Transaction(txId.toString(), accountId, date, "Payroll deposit - " + faker.company().name(),
                            "Income", money(random, 1_800, 5_200));
                }
                String[] m = MERCHANTS[random.nextInt(MERCHANTS.length)];
                yield new Transaction(txId.toString(), accountId, date, m[1], m[0], money(random, 4, 320).negate());
            }
        };
    }

    private static BigDecimal money(Random random, int min, int max) {
        return BigDecimal.valueOf(min + random.nextDouble() * (max - min)).setScale(2, RoundingMode.HALF_UP);
    }

    private static Account withBalance(Account a, BigDecimal balance) {
        return new Account(a.id(), a.type(), a.name(), a.maskedNumber(), balance, a.currency());
    }

    private static int indexOf(List<Account> accounts, String id) {
        for (int i = 0; i < accounts.size(); i++) {
            if (accounts.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private static String id() {
        return UUID.randomUUID().toString();
    }

    static final class Ledger {
        final List<Account> accounts = new ArrayList<>();
        final List<Transaction> transactions = new ArrayList<>();
    }
}
