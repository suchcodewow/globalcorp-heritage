package com.globalcorp.heritage.insurance;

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

import com.globalcorp.heritage.insurance.InsuranceModels.Claim;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimRequest;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimResult;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimStatus;
import com.globalcorp.heritage.insurance.InsuranceModels.Policy;
import com.globalcorp.heritage.insurance.InsuranceModels.PolicyStatus;
import com.globalcorp.heritage.insurance.InsuranceModels.PolicyType;
import com.globalcorp.heritage.support.Seeds;

import net.datafaker.Faker;

/** In-process insurance data for running the UI without globalcorp-insurance. */
@Component
@ConditionalOnProperty(prefix = "globalcorp.services.insurance", name = "mode", havingValue = "stub", matchIfMissing = true)
public class StubInsuranceClient implements InsuranceClient {

    private static final String[] VEHICLES = {
            "Subaru Outback", "Toyota RAV4", "Honda Civic", "Ford F-150", "Tesla Model 3",
            "Mazda CX-5", "Hyundai Ioniq 5", "Jeep Wrangler"};
    private static final String[] PETS = {"Labrador Retriever", "Tabby cat", "Beagle", "Golden Retriever", "Siamese cat"};
    /** Historic claim reasons by policy type, so a claim always makes sense for its policy. */
    private static final Map<PolicyType, String[]> CLAIM_REASONS = Map.of(
            PolicyType.AUTO, new String[] {"Windshield chip repair", "Rear bumper damage in parking lot",
                    "Minor collision at intersection", "Hail damage to hood"},
            PolicyType.HOME, new String[] {"Water damage from burst pipe", "Hail damage to roof",
                    "Fallen tree limb on fence"},
            PolicyType.RENTERS, new String[] {"Stolen bicycle from storage room", "Water damage from upstairs unit"},
            PolicyType.PET, new String[] {"Veterinary visit - ear infection", "Emergency visit - swallowed toy"});

    private final Map<String, Book> books = new ConcurrentHashMap<>();
    private final LocalDate today;

    public StubInsuranceClient() {
        this(LocalDate.now());
    }

    StubInsuranceClient(LocalDate today) {
        this.today = today;
    }

    @Override
    public List<Policy> policies(String username) {
        Book book = book(username);
        synchronized (book) {
            return List.copyOf(book.policies);
        }
    }

    @Override
    public List<Claim> claims(String username) {
        Book book = book(username);
        synchronized (book) {
            return book.claims.stream().sorted(Comparator.comparing(Claim::filedDate).reversed()).toList();
        }
    }

    @Override
    public ClaimResult fileClaim(String username, ClaimRequest req) {
        if (req.description() == null || req.description().isBlank()) {
            return new ClaimResult(false, "Describe what happened.", null);
        }
        if (req.amount() == null || req.amount().signum() <= 0) {
            return new ClaimResult(false, "Enter an estimated amount greater than zero.", null);
        }
        Book book = book(username);
        synchronized (book) {
            Policy policy = book.policies.stream().filter(p -> p.id().equals(req.policyId())).findFirst().orElse(null);
            if (policy == null) {
                return new ClaimResult(false, "Policy not found.", null);
            }
            if (policy.status() == PolicyStatus.LAPSED) {
                return new ClaimResult(false, "Policy " + policy.policyNumber() + " has lapsed.", null);
            }
            Claim claim = new Claim(UUID.randomUUID().toString(), policy.id(),
                    "CLM-" + (100000 + new Random().nextInt(900000)), today, req.description().trim(),
                    req.amount().setScale(2, RoundingMode.HALF_UP), ClaimStatus.SUBMITTED);
            book.claims.add(claim);
            return new ClaimResult(true, "Claim " + claim.claimNumber() + " submitted.", claim);
        }
    }

    private Book book(String username) {
        return books.computeIfAbsent(username, this::generate);
    }

    Book generate(String username) {
        Random random = new Random(Seeds.forUser("insurance", username));
        Faker faker = new Faker(Locale.US, random);
        Book book = new Book();

        int vehicles = 1 + random.nextInt(2);
        for (int i = 0; i < vehicles; i++) {
            String car = (2016 + random.nextInt(10)) + " " + VEHICLES[random.nextInt(VEHICLES.length)];
            book.policies.add(policy(random, PolicyType.AUTO, car, 60, 220, 50_000, 300_000, 500));
        }
        if (random.nextBoolean()) {
            book.policies.add(policy(random, PolicyType.HOME, faker.address().streetAddress(), 90, 260, 250_000, 900_000, 1_000));
        } else {
            book.policies.add(policy(random, PolicyType.RENTERS, faker.address().streetAddress() + ", Apt "
                    + (1 + random.nextInt(40)), 12, 35, 20_000, 60_000, 250));
        }
        if (random.nextInt(100) < 60) {
            book.policies.add(policy(random, PolicyType.LIFE, "Term life - 20 year", 25, 120, 250_000, 1_500_000, 0));
        }
        if (random.nextInt(100) < 35) {
            book.policies.add(policy(random, PolicyType.PET, PETS[random.nextInt(PETS.length)], 25, 70, 5_000, 15_000, 250));
        }

        int claimCount = random.nextInt(4);
        ClaimStatus[] historic = {ClaimStatus.PAID, ClaimStatus.PAID, ClaimStatus.APPROVED, ClaimStatus.IN_REVIEW, ClaimStatus.DENIED};
        // Life policies never get historic claims.
        List<Policy> claimable = book.policies.stream().filter(p -> p.type() != PolicyType.LIFE).toList();
        for (int i = 0; i < claimCount; i++) {
            Policy p = claimable.get(random.nextInt(claimable.size()));
            String[] reasons = CLAIM_REASONS.get(p.type());
            book.claims.add(new Claim(new UUID(random.nextLong(), random.nextLong()).toString(), p.id(),
                    "CLM-" + (100000 + random.nextInt(900000)), today.minusDays(10 + random.nextInt(700)),
                    reasons[random.nextInt(reasons.length)],
                    money(random, 150, 9_000), historic[random.nextInt(historic.length)]));
        }
        return book;
    }

    private Policy policy(Random random, PolicyType type, String item, int premiumMin, int premiumMax,
                          int coverageMin, int coverageMax, int deductible) {
        LocalDate effective = today.minusDays(random.nextInt(330));
        LocalDate expires = type == PolicyType.LIFE ? effective.plusYears(20) : effective.plusYears(1);
        PolicyStatus status = expires.isBefore(today.plusDays(30)) ? PolicyStatus.PENDING_RENEWAL : PolicyStatus.ACTIVE;
        BigDecimal coverage = BigDecimal.valueOf((coverageMin + random.nextInt(coverageMax - coverageMin)) / 1000 * 1000L);
        String number = type.name().charAt(0) + "-" + (10_000_000 + random.nextInt(89_999_999));
        return new Policy(new UUID(random.nextLong(), random.nextLong()).toString(), type, number, item,
                money(random, premiumMin, premiumMax), coverage, BigDecimal.valueOf(deductible), status, effective, expires);
    }

    private static BigDecimal money(Random random, int min, int max) {
        return BigDecimal.valueOf(min + random.nextDouble() * (max - min)).setScale(2, RoundingMode.HALF_UP);
    }

    static final class Book {
        final List<Policy> policies = new ArrayList<>();
        final List<Claim> claims = new ArrayList<>();
    }
}
