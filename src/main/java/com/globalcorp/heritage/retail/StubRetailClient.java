package com.globalcorp.heritage.retail;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.globalcorp.heritage.retail.RetailModels.Address;
import com.globalcorp.heritage.retail.RetailModels.Order;
import com.globalcorp.heritage.retail.RetailModels.OrderItem;
import com.globalcorp.heritage.retail.RetailModels.OrderLine;
import com.globalcorp.heritage.retail.RetailModels.OrderRequest;
import com.globalcorp.heritage.retail.RetailModels.OrderResult;
import com.globalcorp.heritage.retail.RetailModels.OrderStatus;
import com.globalcorp.heritage.retail.RetailModels.Product;
import com.globalcorp.heritage.retail.RetailModels.Profile;
import com.globalcorp.heritage.support.Seeds;

/** In-process catalog and order history for running the UI without globalcorp-retail. */
@Component
@ConditionalOnProperty(prefix = "globalcorp.services.retail", name = "mode", havingValue = "stub", matchIfMissing = true)
public class StubRetailClient implements RetailClient {

    static final List<Product> CATALOG = List.of(
            product("GC-1001", "Noise-Cancelling Headphones", "Electronics", "headphones", "249.99"),
            product("GC-1002", "4K Streaming Stick", "Electronics", "tv", "49.99"),
            product("GC-1003", "Smart Watch Series 5", "Electronics", "smartwatch", "329.00"),
            product("GC-1004", "Wireless Charging Pad", "Electronics", "battery-charging", "29.99"),
            product("GC-2001", "Cast Iron Skillet 12\"", "Home & Kitchen", "fire", "39.95"),
            product("GC-2002", "Pour-Over Coffee Set", "Home & Kitchen", "cup-hot", "54.00"),
            product("GC-2003", "Linen Sheet Set (Queen)", "Home & Kitchen", "house-heart", "119.00"),
            product("GC-3001", "Trail Running Shoes", "Outdoors", "person-walking", "134.50"),
            product("GC-3002", "Insulated Water Bottle", "Outdoors", "droplet", "32.00"),
            product("GC-3003", "Two-Person Tent", "Outdoors", "tree", "219.00"),
            product("GC-4001", "Hardcover Notebook 3-Pack", "Office", "journal-bookmark", "18.75"),
            product("GC-4002", "Ergonomic Desk Chair", "Office", "person-workspace", "289.00"));

    private static final Map<String, Product> BY_SKU =
            CATALOG.stream().collect(Collectors.toMap(Product::sku, Function.identity()));

    private final Map<String, List<Order>> orders = new ConcurrentHashMap<>();
    private final Map<String, Profile> profiles = new ConcurrentHashMap<>();
    private final LocalDate today;

    public StubRetailClient() {
        this(LocalDate.now());
    }

    StubRetailClient(LocalDate today) {
        this.today = today;
    }

    @Override
    public List<Product> catalog() {
        return CATALOG;
    }

    @Override
    public List<Order> orders(String username) {
        List<Order> list = history(username);
        synchronized (list) {
            return list.stream().sorted(Comparator.comparing(Order::placedDate).reversed()).toList();
        }
    }

    @Override
    public Optional<Order> order(String username, String orderId) {
        List<Order> list = history(username);
        synchronized (list) {
            return list.stream().filter(o -> o.id().equals(orderId)).findFirst();
        }
    }

    @Override
    public Profile profile(String username) {
        return profiles.computeIfAbsent(username, u -> StubProfiles.generate(u, today));
    }

    @Override
    public OrderResult placeOrder(String username, OrderRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            return new OrderResult(false, "Your cart is empty.", null);
        }
        Address shipTo = request.shippingAddress() == null
                ? profile(username).shippingAddress()
                : request.shippingAddress().trimmed();
        if (!shipTo.isComplete()) {
            return new OrderResult(false, "Enter a complete shipping address.", null);
        }
        List<OrderItem> items = new ArrayList<>();
        for (OrderLine line : request.items()) {
            Product p = BY_SKU.get(line.sku());
            if (p == null || line.quantity() < 1 || line.quantity() > 99) {
                return new OrderResult(false, "One or more items are unavailable.", null);
            }
            items.add(new OrderItem(p.sku(), p.name(), line.quantity(), p.price()));
        }
        Order order = new Order(UUID.randomUUID().toString(), "GC" + (10_000_000 + new Random().nextInt(89_999_999)),
                today, OrderStatus.PROCESSING, List.copyOf(items), total(items), shipTo);
        List<Order> list = history(username);
        synchronized (list) {
            list.add(order);
        }
        return new OrderResult(true, "Order " + order.orderNumber() + " placed.", order);
    }

    private List<Order> history(String username) {
        return orders.computeIfAbsent(username, this::generate);
    }

    List<Order> generate(String username) {
        Random random = new Random(Seeds.forUser("retail", username));
        Address shipTo = profile(username).shippingAddress();
        List<Order> list = new ArrayList<>();
        int count = 3 + random.nextInt(8);
        for (int i = 0; i < count; i++) {
            int lines = 1 + random.nextInt(3);
            List<OrderItem> items = new ArrayList<>();
            for (int j = 0; j < lines; j++) {
                Product p = CATALOG.get(random.nextInt(CATALOG.size()));
                if (items.stream().noneMatch(it -> it.sku().equals(p.sku()))) {
                    items.add(new OrderItem(p.sku(), p.name(), 1 + random.nextInt(2), p.price()));
                }
            }
            int age = random.nextInt(365);
            OrderStatus status = age < 3 ? OrderStatus.PROCESSING
                    : age < 8 ? OrderStatus.SHIPPED
                    : random.nextInt(12) == 0 ? OrderStatus.RETURNED : OrderStatus.DELIVERED;
            list.add(new Order(new UUID(random.nextLong(), random.nextLong()).toString(),
                    "GC" + (10_000_000 + random.nextInt(89_999_999)), today.minusDays(age), status,
                    List.copyOf(items), total(items), shipTo));
        }
        return list;
    }

    private static BigDecimal total(List<OrderItem> items) {
        return items.stream().map(OrderItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static Product product(String sku, String name, String category, String icon, String price) {
        return new Product(sku, name, category, icon, new BigDecimal(price));
    }
}
