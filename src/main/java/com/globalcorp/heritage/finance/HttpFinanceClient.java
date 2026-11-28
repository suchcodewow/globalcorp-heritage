package com.globalcorp.heritage.finance;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.globalcorp.heritage.finance.FinanceModels.Account;
import com.globalcorp.heritage.finance.FinanceModels.Transaction;
import com.globalcorp.heritage.finance.FinanceModels.TransferRequest;
import com.globalcorp.heritage.finance.FinanceModels.TransferResult;

/** Calls globalcorp-finance. Enabled with {@code FINANCE_MODE=http}. */
@Component
@ConditionalOnProperty(prefix = "globalcorp.services.finance", name = "mode", havingValue = "http")
public class HttpFinanceClient implements FinanceClient {

    private final RestClient http;

    public HttpFinanceClient(RestClient.Builder builder, @Value("${globalcorp.services.finance.url}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    @Override
    public List<Account> accounts(String username) {
        return http.get().uri("/api/v1/users/{u}/accounts", username)
                .retrieve().body(new ParameterizedTypeReference<List<Account>>() { });
    }

    @Override
    public List<Transaction> transactions(String username, String accountId, int limit) {
        return http.get().uri(b -> {
                    b.path("/api/v1/users/{u}/transactions").queryParam("limit", limit);
                    if (accountId != null) {
                        b.queryParam("accountId", accountId);
                    }
                    return b.build(username);
                })
                .retrieve().body(new ParameterizedTypeReference<List<Transaction>>() { });
    }

    @Override
    public TransferResult transfer(String username, TransferRequest request) {
        return http.post().uri("/api/v1/users/{u}/transfers", username)
                .body(request)
                .retrieve().body(TransferResult.class);
    }
}
