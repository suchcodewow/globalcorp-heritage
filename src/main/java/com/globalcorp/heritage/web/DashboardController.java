package com.globalcorp.heritage.web;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.globalcorp.heritage.auth.CurrentUser;
import com.globalcorp.heritage.finance.FinanceClient;
import com.globalcorp.heritage.finance.FinanceModels.Account;
import com.globalcorp.heritage.insurance.InsuranceClient;
import com.globalcorp.heritage.insurance.InsuranceModels.Policy;
import com.globalcorp.heritage.insurance.InsuranceModels.PolicyStatus;
import com.globalcorp.heritage.retail.RetailClient;
import com.globalcorp.heritage.retail.RetailModels.Order;

@Controller
public class DashboardController {

    private final FinanceClient finance;
    private final InsuranceClient insurance;
    private final RetailClient retail;

    public DashboardController(FinanceClient finance, InsuranceClient insurance, RetailClient retail) {
        this.finance = finance;
        this.insurance = insurance;
        this.retail = retail;
    }

    @GetMapping("/")
    public String dashboard(@SessionAttribute("gc.currentUser") CurrentUser user, Model model) {
        List<Account> accounts = finance.accounts(user.username());
        BigDecimal cash = accounts.stream().filter(Account::transferable)
                .map(Account::balance).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Policy> policies = insurance.policies(user.username());
        long activePolicies = policies.stream().filter(p -> p.status() != PolicyStatus.LAPSED).count();
        BigDecimal premiums = policies.stream().map(Policy::monthlyPremium).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Order> orders = retail.orders(user.username());

        model.addAttribute("accounts", accounts);
        model.addAttribute("cash", cash);
        model.addAttribute("recentTransactions", finance.transactions(user.username(), null, 5));
        model.addAttribute("activePolicies", activePolicies);
        model.addAttribute("monthlyPremiums", premiums);
        model.addAttribute("openClaims", insurance.claims(user.username()).stream()
                .filter(c -> switch (c.status()) { case SUBMITTED, IN_REVIEW -> true; default -> false; })
                .count());
        model.addAttribute("recentOrders", orders.stream().limit(3).toList());
        model.addAttribute("orderCount", orders.size());
        return "dashboard";
    }
}
