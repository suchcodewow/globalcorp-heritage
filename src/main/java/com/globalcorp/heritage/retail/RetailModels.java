package com.globalcorp.heritage.retail;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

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

    public record Order(
            String id,
            String orderNumber,
            LocalDate placedDate,
            OrderStatus status,
            List<OrderItem> items,
            BigDecimal total) {

        public int itemCount() {
            return items.stream().mapToInt(OrderItem::quantity).sum();
        }
    }

    public record OrderLine(String sku, int quantity) {
    }

    public record OrderRequest(List<OrderLine> items) {
    }

    public record OrderResult(boolean success, String message, Order order) {
    }
}
