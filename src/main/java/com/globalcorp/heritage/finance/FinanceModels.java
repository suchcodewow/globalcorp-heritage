package com.globalcorp.heritage.finance;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Finance DTOs. Field names match the globalcorp-finance REST contract (docs/api-contracts.md). */
public final class FinanceModels {

    private FinanceModels() {
    }

    public enum AccountType { CHECKING, SAVINGS, CREDIT_CARD, BROKERAGE }

    public record Account(
            String id,
            AccountType type,
            String name,
            String maskedNumber,
            BigDecimal balance,
            String currency) {

        /** Credit cards carry a balance owed; everything else is an asset. */
        public boolean liability() {
            return type == AccountType.CREDIT_CARD;
        }

        public boolean transferable() {
            return type == AccountType.CHECKING || type == AccountType.SAVINGS;
        }
    }

    public record Transaction(
            String id,
            String accountId,
            LocalDate date,
            String description,
            String category,
            BigDecimal amount) {
    }

    public record TransferRequest(String fromAccountId, String toAccountId, BigDecimal amount, String memo) {
    }

    public record TransferResult(boolean success, String message, String confirmationId) {
    }
}
