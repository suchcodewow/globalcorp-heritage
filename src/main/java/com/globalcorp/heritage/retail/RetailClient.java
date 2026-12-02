package com.globalcorp.heritage.retail;

import java.util.List;
import java.util.Optional;

import com.globalcorp.heritage.retail.RetailModels.Order;
import com.globalcorp.heritage.retail.RetailModels.OrderRequest;
import com.globalcorp.heritage.retail.RetailModels.OrderResult;
import com.globalcorp.heritage.retail.RetailModels.Product;
import com.globalcorp.heritage.retail.RetailModels.Profile;

/** Access to the product catalog and a customer's orders, created on first request for unknown users. */
public interface RetailClient {

    List<Product> catalog();

    /** Most recent first. */
    List<Order> orders(String username);

    Optional<Order> order(String username, String orderId);

    /** The shipping address and card on file, generated on first request for an unknown user. */
    Profile profile(String username);

    OrderResult placeOrder(String username, OrderRequest request);
}
