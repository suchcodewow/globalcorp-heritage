package com.globalcorp.heritage.retail;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Retail DTOs. Field names match the globalcorp-retail REST contract (docs/api-contracts.md). */
public final class RetailModels {

    private RetailModels() {
    }

    public enum OrderStatus { PROCESSING, SHIPPED, DELIVERED, RETURNED }

    public record Product(String sku, String name, String category, String icon, BigDecimal price) {
    }

    public record OrderItem(String sku, String name, int quantity, BigDecimal unitPrice) {
        public BigDecimal lineTotal() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }

    /** A shipping address. {@code line2} is an empty string when there is none, never null. */
    public record Address(
            String fullName,
            String line1,
            String line2,
            String city,
            String state,
            String postalCode,
            String country) {

        private static final int MAX_FIELD = 100;

        /** Same rule the retail service applies: the required fields are filled in and not oversized. */
        @JsonIgnore
        public boolean isComplete() {
            return ok(fullName) && ok(line1) && ok(city) && ok(state) && ok(country)
                    && ok(postalCode) && postalCode.trim().length() >= 3 && postalCode.trim().length() <= 10
                    && (line2 == null || line2.trim().length() <= MAX_FIELD);
        }

        public Address trimmed() {
            return new Address(t(fullName), t(line1), t(line2), t(city), t(state), t(postalCode), t(country));
        }

        private static boolean ok(String value) {
            return value != null && !value.isBlank() && value.trim().length() <= MAX_FIELD;
        }

        private static String t(String value) {
            return value == null ? "" : value.trim();
        }
    }

    /** The card on file. Only the last four digits exist anywhere; the full number is never stored. */
    public record PaymentCard(String brand, String last4, int expMonth, int expYear, String holderName) {

        /** For display: asterisks with the last four digits, such as {@code **** **** **** 4242}. */
        @JsonIgnore
        public String maskedNumber() {
            return "**** **** **** " + last4;
        }

        @JsonIgnore
        public String expiry() {
            return "%02d/%02d".formatted(expMonth, expYear % 100);
        }
    }

    public record Profile(Address shippingAddress, PaymentCard card) {
    }

    public record Order(
            String id,
            String orderNumber,
            LocalDate placedDate,
            OrderStatus status,
            List<OrderItem> items,
            BigDecimal total,
            Address shippingAddress) {

        public int itemCount() {
            return items.stream().mapToInt(OrderItem::quantity).sum();
        }
    }

    public record OrderLine(String sku, int quantity) {
    }

    /** {@code shippingAddress} is optional; the retail service falls back to the address on file. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record OrderRequest(List<OrderLine> items, Address shippingAddress) {

        public static OrderRequest of(List<OrderLine> items) {
            return new OrderRequest(items, null);
        }
    }

    public record OrderResult(boolean success, String message, Order order) {
    }
}
