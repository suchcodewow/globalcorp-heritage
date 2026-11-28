package com.globalcorp.heritage.insurance;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Insurance DTOs. Field names match the globalcorp-insurance REST contract (docs/api-contracts.md). */
public final class InsuranceModels {

    private InsuranceModels() {
    }

    public enum PolicyType { AUTO, HOME, RENTERS, LIFE, PET }

    public enum PolicyStatus { ACTIVE, PENDING_RENEWAL, LAPSED }

    public enum ClaimStatus { SUBMITTED, IN_REVIEW, APPROVED, PAID, DENIED }

    public record Policy(
            String id,
            PolicyType type,
            String policyNumber,
            String insuredItem,
            BigDecimal monthlyPremium,
            BigDecimal coverageAmount,
            BigDecimal deductible,
            PolicyStatus status,
            LocalDate effectiveDate,
            LocalDate expirationDate) {
    }

    public record Claim(
            String id,
            String policyId,
            String claimNumber,
            LocalDate filedDate,
            String description,
            BigDecimal amount,
            ClaimStatus status) {
    }

    public record ClaimRequest(String policyId, String description, BigDecimal amount) {
    }

    public record ClaimResult(boolean success, String message, Claim claim) {
    }
}
