package com.globalcorp.heritage.insurance;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.globalcorp.heritage.insurance.InsuranceModels.Claim;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimRequest;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimResult;
import com.globalcorp.heritage.insurance.InsuranceModels.Policy;

/** Calls globalcorp-insurance. Enabled with {@code INSURANCE_MODE=http}. */
@Component
@ConditionalOnProperty(prefix = "globalcorp.services.insurance", name = "mode", havingValue = "http")
public class HttpInsuranceClient implements InsuranceClient {

    private final RestClient http;

    public HttpInsuranceClient(RestClient.Builder builder, @Value("${globalcorp.services.insurance.url}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    @Override
    public List<Policy> policies(String username) {
        return http.get().uri("/api/v1/users/{u}/policies", username)
                .retrieve().body(new ParameterizedTypeReference<List<Policy>>() { });
    }

    @Override
    public List<Claim> claims(String username) {
        return http.get().uri("/api/v1/users/{u}/claims", username)
                .retrieve().body(new ParameterizedTypeReference<List<Claim>>() { });
    }

    @Override
    public ClaimResult fileClaim(String username, ClaimRequest request) {
        return http.post().uri("/api/v1/users/{u}/claims", username)
                .body(request)
                .retrieve().body(ClaimResult.class);
    }
}
