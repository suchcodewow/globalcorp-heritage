package com.globalcorp.heritage.retail;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.globalcorp.heritage.retail.RetailModels.Order;
import com.globalcorp.heritage.retail.RetailModels.OrderRequest;
import com.globalcorp.heritage.retail.RetailModels.OrderResult;
import com.globalcorp.heritage.retail.RetailModels.Product;
import com.globalcorp.heritage.retail.RetailModels.Profile;

/** Calls globalcorp-retail. Enabled with {@code RETAIL_MODE=http}. */
@Component
@ConditionalOnProperty(prefix = "globalcorp.services.retail", name = "mode", havingValue = "http")
public class HttpRetailClient implements RetailClient {

    private final RestClient http;

    public HttpRetailClient(RestClient.Builder builder, @Value("${globalcorp.services.retail.url}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    @Override
    public List<Product> catalog() {
        return http.get().uri("/api/v1/products")
                .retrieve().body(new ParameterizedTypeReference<List<Product>>() { });
    }

    @Override
    public List<Order> orders(String username) {
        return http.get().uri("/api/v1/users/{u}/orders", username)
                .retrieve().body(new ParameterizedTypeReference<List<Order>>() { });
    }

    @Override
    public Optional<Order> order(String username, String orderId) {
        // 404 means "no such order" (the body is problem+json, not an Order); other errors are outages.
        return http.get().uri("/api/v1/users/{u}/orders/{id}", username, orderId)
                .exchange((req, res) -> {
                    if (res.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                        return Optional.<Order>empty();
                    }
                    if (res.getStatusCode().isError()) {
                        throw new RestClientException("Retail service returned " + res.getStatusCode());
                    }
                    return Optional.ofNullable(res.bodyTo(Order.class));
                });
    }

    @Override
    public Profile profile(String username) {
        return http.get().uri("/api/v1/users/{u}/profile", username)
                .retrieve().body(Profile.class);
    }

    @Override
    public OrderResult placeOrder(String username, OrderRequest request) {
        return http.post().uri("/api/v1/users/{u}/orders", username)
                .body(request)
                .retrieve().body(OrderResult.class);
    }
}
