package com.globalcorp.heritage.retail;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import com.globalcorp.heritage.auth.CurrentUser;
import com.globalcorp.heritage.retail.RetailModels.Order;
import com.globalcorp.heritage.retail.RetailModels.OrderLine;
import com.globalcorp.heritage.retail.RetailModels.OrderRequest;

@Controller
@RequestMapping("/retail")
public class RetailController {

    private final RetailClient retail;

    public RetailController(RetailClient retail) {
        this.retail = retail;
    }

    @GetMapping
    public String overview(@SessionAttribute("gc.currentUser") CurrentUser user, Model model) {
        model.addAttribute("orders", retail.orders(user.username()));
        model.addAttribute("catalog", retail.catalog());
        return "retail/overview";
    }

    @GetMapping("/orders/{id}")
    public String order(@SessionAttribute("gc.currentUser") CurrentUser user, @PathVariable String id, Model model) {
        Order order = retail.order(user.username(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        model.addAttribute("order", order);
        return "retail/order";
    }

    /** Re-places every line of a previous order, then shows the new order. */
    @PostMapping("/orders/{id}/reorder")
    public String reorder(@SessionAttribute("gc.currentUser") CurrentUser user, @PathVariable String id) {
        Order previous = retail.order(user.username(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        List<OrderLine> lines = previous.items().stream().map(i -> new OrderLine(i.sku(), i.quantity())).toList();
        var result = retail.placeOrder(user.username(), new OrderRequest(lines, previous.shippingAddress()));
        if (!result.success() || result.order() == null) {
            return "redirect:/retail/orders/" + id + "?reorderFailed";
        }
        return "redirect:/retail/orders/" + result.order().id() + "?placed";
    }
}
