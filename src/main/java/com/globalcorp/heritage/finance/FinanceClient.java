package com.globalcorp.heritage.finance;

import java.util.List;

import com.globalcorp.heritage.finance.FinanceModels.Account;
import com.globalcorp.heritage.finance.FinanceModels.Transaction;
import com.globalcorp.heritage.finance.FinanceModels.TransferRequest;
import com.globalcorp.heritage.finance.FinanceModels.TransferResult;

/**
 * Access to a customer's banking data. Implementations must "get or create": an unknown
 * username gets freshly generated accounts and history on first request.
 */
public interface FinanceClient {

    List<Account> accounts(String username);

    /** Most recent first. {@code accountId} may be null for all accounts. */
    List<Transaction> transactions(String username, String accountId, int limit);

    TransferResult transfer(String username, TransferRequest request);
}
