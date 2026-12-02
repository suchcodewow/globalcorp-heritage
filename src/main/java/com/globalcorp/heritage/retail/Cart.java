package com.globalcorp.heritage.retail;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.globalcorp.heritage.retail.RetailModels.OrderLine;

import jakarta.servlet.http.HttpSession;

/** A signed-in user's shopping cart, kept in their HTTP session: SKU to quantity, in the order added. */
public final class Cart implements Serializable {

    static final String SESSION_KEY = "gc.cart";
    public static final int MAX_QUANTITY = 99;

    private final Map<String, Integer> quantities = new LinkedHashMap<>();

    /** The session's cart, created and stored on first use. */
    public static Cart of(HttpSession session) {
        synchronized (session) {
            if (session.getAttribute(SESSION_KEY) instanceof Cart cart) {
                return cart;
            }
            Cart cart = new Cart();
            session.setAttribute(SESSION_KEY, cart);
            return cart;
        }
    }

    /** The session's cart if it has one, without creating a session or a cart. */
    public static Cart peek(HttpSession session) {
        return session != null && session.getAttribute(SESSION_KEY) instanceof Cart cart ? cart : new Cart();
    }

    public synchronized void add(String sku, int quantity) {
        quantities.merge(sku, clamp(quantity), (a, b) -> Math.min(MAX_QUANTITY, a + b));
    }

    /** Sets a line's quantity. Zero or less removes it. */
    public synchronized void set(String sku, int quantity) {
        if (quantity <= 0) {
            quantities.remove(sku);
        } else if (quantities.containsKey(sku)) {
            quantities.put(sku, clamp(quantity));
        }
    }

    public synchronized void remove(String sku) {
        quantities.remove(sku);
    }

    public synchronized void clear() {
        quantities.clear();
    }

    public synchronized boolean isEmpty() {
        return quantities.isEmpty();
    }

    /** Total number of items, counting each unit. */
    public synchronized int count() {
        return quantities.values().stream().mapToInt(Integer::intValue).sum();
    }

    public synchronized Map<String, Integer> quantities() {
        return Map.copyOf(new LinkedHashMap<>(quantities));
    }

    public synchronized List<OrderLine> orderLines() {
        return quantities.entrySet().stream().map(e -> new OrderLine(e.getKey(), e.getValue())).toList();
    }

    private static int clamp(int quantity) {
        return Math.max(1, Math.min(MAX_QUANTITY, quantity));
    }
}
