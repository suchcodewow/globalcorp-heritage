package com.globalcorp.heritage.retail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import com.globalcorp.heritage.auth.CurrentUser;
import com.globalcorp.heritage.retail.RetailModels.Address;
import com.globalcorp.heritage.retail.RetailModels.OrderRequest;
import com.globalcorp.heritage.retail.RetailModels.OrderResult;
import com.globalcorp.heritage.retail.RetailModels.Product;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Quick view, the shopping cart, and checkout. The cart lives in the HTTP session. */
@Controller
@RequestMapping("/retail")
public class CartController {

    /** One cart row: a catalog product, how many, and the line total. */
    public record CartLine(Product product, int quantity, BigDecimal lineTotal) {
    }

    private final RetailClient retail;

    public CartController(RetailClient retail) {
        this.retail = retail;
    }

    /** htmx: the body of the quick view modal. */
    @GetMapping("/products/{sku}/quickview")
    public String quickView(@PathVariable String sku, Model model) {
        Product product = product(sku);
        model.addAttribute("product", product);
        model.addAttribute("copy", ProductContent.forProduct(product));
        model.addAttribute("maxQuantity", Cart.MAX_QUANTITY);
        return "retail/quickview";
    }

    /** htmx: adds to the cart and answers with a confirmation. Plain form posts go to the cart page. */
    @PostMapping("/cart/add")
    public String add(HttpSession session,
                      @RequestParam String sku,
                      @RequestParam(defaultValue = "1") int quantity,
                      @RequestHeader(value = "HX-Request", required = false) String htmx,
                      HttpServletResponse response,
                      Model model) {
        Product product = product(sku);
        int qty = Math.max(1, Math.min(Cart.MAX_QUANTITY, quantity));
        Cart cart = Cart.of(session);
        cart.add(product.sku(), qty);
        if (htmx == null) {
            return "redirect:/retail/cart";
        }
        response.setHeader("HX-Trigger", "cartChanged");
        model.addAttribute("product", product);
        model.addAttribute("added", qty);
        model.addAttribute("cartCount", cart.count());
        return "retail/fragments :: added";
    }

    /** htmx: the cart count shown in the navigation bar. */
    @GetMapping("/cart/badge")
    public String badge(HttpSession session, Model model) {
        model.addAttribute("cartCount", Cart.peek(session).count());
        return "fragments/layout :: cartBadge";
    }

    @GetMapping("/cart")
    public String cart(HttpSession session, Model model) {
        addCart(model, Cart.peek(session));
        return "retail/cart";
    }

    @PostMapping("/cart/update")
    public String update(HttpSession session, @RequestParam String sku, @RequestParam int quantity) {
        Cart.of(session).set(sku, quantity);
        return "redirect:/retail/cart";
    }

    @PostMapping("/cart/remove")
    public String remove(HttpSession session, @RequestParam String sku) {
        Cart.of(session).remove(sku);
        return "redirect:/retail/cart";
    }

    @GetMapping("/checkout")
    public String checkout(@SessionAttribute("gc.currentUser") CurrentUser user, HttpSession session, Model model) {
        Cart cart = Cart.peek(session);
        if (cart.isEmpty()) {
            return "redirect:/retail/cart";
        }
        RetailModels.Profile profile = retail.profile(user.username());
        addCart(model, cart);
        model.addAttribute("address", withName(profile.shippingAddress(), user));
        model.addAttribute("card", withHolder(profile.card(), user));
        return "retail/checkout";
    }

    /*
     * The retail service generates a profile with its own random name, but the person is whoever
     * signed in: the header shows their display name (first name = the username they typed), so
     * the shipping name and card holder use that same name. The street address and card digits
     * still come from the profile.
     */
    private static Address withName(Address a, CurrentUser user) {
        return a == null ? null
                : new Address(user.displayName(), a.line1(), a.line2(), a.city(), a.state(), a.postalCode(), a.country());
    }

    private static RetailModels.PaymentCard withHolder(RetailModels.PaymentCard c, CurrentUser user) {
        return c == null ? null
                : new RetailModels.PaymentCard(c.brand(), c.last4(), c.expMonth(), c.expYear(),
                        user.displayName().toUpperCase(java.util.Locale.ROOT));
    }

    /** Places the order for everything in the cart, then shows it in the order history. */
    @PostMapping("/checkout")
    public String placeOrder(@SessionAttribute("gc.currentUser") CurrentUser user,
                             HttpSession session,
                             @RequestParam(defaultValue = "") String fullName,
                             @RequestParam(defaultValue = "") String line1,
                             @RequestParam(defaultValue = "") String line2,
                             @RequestParam(defaultValue = "") String city,
                             @RequestParam(defaultValue = "") String state,
                             @RequestParam(defaultValue = "") String postalCode,
                             @RequestParam(defaultValue = "") String country,
                             Model model) {
        Cart cart = Cart.of(session);
        if (cart.isEmpty()) {
            return "redirect:/retail/cart";
        }
        Address address = new Address(fullName, line1, line2, city, state, postalCode, country).trimmed();
        OrderResult result = address.isComplete()
                ? retail.placeOrder(user.username(), new OrderRequest(cart.orderLines(), address))
                : new OrderResult(false, "Enter a complete shipping address.", null);
        if (result.success() && result.order() != null) {
            cart.clear();
            return "redirect:/retail/orders/" + result.order().id() + "?placed";
        }
        addCart(model, cart);
        model.addAttribute("address", address);
        model.addAttribute("card", withHolder(retail.profile(user.username()).card(), user));
        model.addAttribute("error", result.message());
        return "retail/checkout";
    }

    private void addCart(Model model, Cart cart) {
        Map<String, Product> bySku = retail.catalog().stream()
                .collect(Collectors.toMap(Product::sku, Function.identity()));
        List<CartLine> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<String, Integer> entry : cart.quantities().entrySet()) {
            Product product = bySku.get(entry.getKey());
            if (product != null) {
                BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(entry.getValue()));
                lines.add(new CartLine(product, entry.getValue(), lineTotal));
                subtotal = subtotal.add(lineTotal);
            }
        }
        model.addAttribute("lines", lines);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("maxQuantity", Cart.MAX_QUANTITY);
    }

    private Product product(String sku) {
        return retail.catalog().stream().filter(p -> p.sku().equals(sku)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}
