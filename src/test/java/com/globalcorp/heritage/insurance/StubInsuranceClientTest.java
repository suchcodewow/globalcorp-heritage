package com.globalcorp.heritage.insurance;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.globalcorp.heritage.insurance.InsuranceModels.ClaimRequest;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimResult;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimStatus;
import com.globalcorp.heritage.insurance.InsuranceModels.Policy;
import com.globalcorp.heritage.insurance.InsuranceModels.PolicyType;

class StubInsuranceClientTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    private final StubInsuranceClient client = new StubInsuranceClient(TODAY);

    @Test
    void everyCustomerHasAutoAndHomeOrRenters() {
        for (String user : List.of("a", "b", "c", "d", "e")) {
            List<Policy> policies = client.policies(user);
            assertThat(policies).extracting(Policy::type).contains(PolicyType.AUTO);
            assertThat(policies).extracting(Policy::type).containsAnyOf(PolicyType.HOME, PolicyType.RENTERS);
        }
    }

    @Test
    void generationIsDeterministic() {
        assertThat(new StubInsuranceClient(TODAY).policies("jdoe")).isEqualTo(client.policies("jdoe"));
        assertThat(new StubInsuranceClient(TODAY).claims("jdoe")).isEqualTo(client.claims("jdoe"));
    }

    @Test
    void policiesHaveSaneTerms() {
        assertThat(client.policies("jdoe")).allSatisfy(p -> {
            assertThat(p.expirationDate()).isAfter(p.effectiveDate());
            assertThat(p.monthlyPremium().signum()).isPositive();
            assertThat(p.coverageAmount().signum()).isPositive();
        });
    }

    @Test
    void historicClaimsMatchTheirPolicyType() {
        for (String user : List.of("a", "b", "c", "d", "e", "f", "g", "h")) {
            var byId = client.policies(user).stream()
                    .collect(java.util.stream.Collectors.toMap(Policy::id, Policy::type));
            assertThat(client.claims(user)).allSatisfy(c -> {
                PolicyType type = byId.get(c.policyId());
                assertThat(type).isNotEqualTo(PolicyType.LIFE);
                if (type == PolicyType.PET) {
                    assertThat(c.description()).containsAnyOf("visit");
                }
            });
        }
    }

    @Test
    void filingAClaimAddsItAtTheTop() {
        Policy policy = client.policies("jdoe").get(0);
        ClaimResult r = client.fileClaim("jdoe", new ClaimRequest(policy.id(), "  Cracked windshield ", new BigDecimal("450")));

        assertThat(r.success()).isTrue();
        assertThat(r.claim().status()).isEqualTo(ClaimStatus.SUBMITTED);
        assertThat(r.claim().description()).isEqualTo("Cracked windshield");
        assertThat(client.claims("jdoe").get(0).id()).isEqualTo(r.claim().id());
    }

    @Test
    void claimValidation() {
        String policyId = client.policies("jdoe").get(0).id();
        assertThat(client.fileClaim("jdoe", new ClaimRequest(policyId, " ", BigDecimal.TEN)).success()).isFalse();
        assertThat(client.fileClaim("jdoe", new ClaimRequest(policyId, "x", null)).success()).isFalse();
        assertThat(client.fileClaim("jdoe", new ClaimRequest("missing", "x", BigDecimal.TEN)).success()).isFalse();
    }
}
