package com.globalcorp.heritage.retail;

import java.util.List;
import java.util.Optional;

import com.globalcorp.heritage.retail.RetailModels.Order;
import com.globalcorp.heritage.retail.RetailModels.OrderRequest;
import com.globalcorp.heritage.retail.RetailModels.OrderResult;
import com.globalcorp.heritage.retail.RetailModels.Product;

/** Access to the product catalog and a customer's orders, created on first request for unknown users. */
public interface RetailClient {

    List<Product> catalog();

    /** Most recent first. */
    List<Order> orders(String username);

    Optional<Order> order(String username, String orderId);

    OrderResult placeOrder(String username, OrderRequest request);
}
