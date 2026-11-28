package com.globalcorp.heritage.retail;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.globalcorp.heritage.retail.RetailModels.Order;
import com.globalcorp.heritage.retail.RetailModels.OrderLine;
import com.globalcorp.heritage.retail.RetailModels.OrderRequest;
import com.globalcorp.heritage.retail.RetailModels.OrderResult;
import com.globalcorp.heritage.retail.RetailModels.OrderStatus;

class StubRetailClientTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    private final StubRetailClient client = new StubRetailClient(TODAY);

    @Test
    void catalogHasUniqueSkus() {
        assertThat(client.catalog()).extracting(RetailModels.Product::sku).doesNotHaveDuplicates();
    }

    @Test
    void newUserGetsOrderHistoryNewestFirst() {
        List<Order> orders = client.orders("jdoe");
        assertThat(orders).hasSizeBetween(3, 10);
        for (int i = 1; i < orders.size(); i++) {
            assertThat(orders.get(i - 1).placedDate()).isAfterOrEqualTo(orders.get(i).placedDate());
        }
    }

    @Test
    void orderTotalsMatchLineItems() {
        assertThat(client.orders("jdoe")).allSatisfy(o -> {
            BigDecimal sum = o.items().stream().map(RetailModels.OrderItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            assertThat(o.total()).isEqualByComparingTo(sum);
            assertThat(o.items()).isNotEmpty();
        });
    }

    @Test
    void generationIsDeterministic() {
        assertThat(new StubRetailClient(TODAY).orders("jdoe")).isEqualTo(client.orders("jdoe"));
    }

    @Test
    void placingAnOrderAddsAProcessingOrder() {
        OrderResult r = client.placeOrder("jdoe", new OrderRequest(List.of(new OrderLine("GC-1002", 2))));

        assertThat(r.success()).isTrue();
        assertThat(r.order().status()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(r.order().total()).isEqualByComparingTo("99.98");
        assertThat(client.order("jdoe", r.order().id())).contains(r.order());
    }

    @Test
    void rejectsEmptyOrUnknownItems() {
        assertThat(client.placeOrder("jdoe", new OrderRequest(List.of())).success()).isFalse();
        assertThat(client.placeOrder("jdoe", new OrderRequest(List.of(new OrderLine("NOPE", 1)))).success()).isFalse();
        assertThat(client.placeOrder("jdoe", new OrderRequest(List.of(new OrderLine("GC-1002", 0)))).success()).isFalse();
    }

    @Test
    void unknownOrderIsEmpty() {
        assertThat(client.order("jdoe", "missing")).isEmpty();
    }
}
