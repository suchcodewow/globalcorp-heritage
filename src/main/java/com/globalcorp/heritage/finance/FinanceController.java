package com.globalcorp.heritage.finance;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.globalcorp.heritage.auth.CurrentUser;
import com.globalcorp.heritage.finance.FinanceModels.Account;
import com.globalcorp.heritage.finance.FinanceModels.TransferRequest;
import com.globalcorp.heritage.finance.FinanceModels.TransferResult;

import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/finance")
public class FinanceController {

    private final FinanceClient finance;

    public FinanceController(FinanceClient finance) {
        this.finance = finance;
    }

    @GetMapping
    public String overview(@SessionAttribute("gc.currentUser") CurrentUser user,
                           @RequestParam(required = false) String account,
                           Model model) {
        List<Account> accounts = finance.accounts(user.username());
        model.addAttribute("accounts", accounts);
        model.addAttribute("netWorth", netWorth(accounts));
        model.addAttribute("selectedAccount", account);
        model.addAttribute("transactions", finance.transactions(user.username(), account, 25));
        return "finance/overview";
    }

    /** htmx fragment: the transactions table, reloaded after a transfer. */
    @GetMapping("/transactions")
    public String ledger(@SessionAttribute("gc.currentUser") CurrentUser user,
                         @RequestParam(required = false) String account,
                         Model model) {
        model.addAttribute("selectedAccount", account);
        model.addAttribute("transactions", finance.transactions(user.username(), account, 25));
        return "finance/overview :: ledger";
    }

    /**
     * htmx endpoint: performs the transfer and re-renders the summary (balances + form + result).
     * On success it also fires {@code ledgerChanged} so the transactions table refreshes.
     */
    @PostMapping("/transfer")
    public String transfer(@SessionAttribute("gc.currentUser") CurrentUser user,
                           @RequestParam String fromAccountId,
                           @RequestParam String toAccountId,
                           @RequestParam(required = false) BigDecimal amount,
                           @RequestParam(required = false) String memo,
                           Model model,
                           HttpServletResponse response) {
        TransferResult result = finance.transfer(user.username(),
                new TransferRequest(fromAccountId, toAccountId, amount, memo));
        if (result.success()) {
            response.setHeader("HX-Trigger", "ledgerChanged");
        }
        List<Account> accounts = finance.accounts(user.username());
        model.addAttribute("result", result);
        model.addAttribute("accounts", accounts);
        model.addAttribute("netWorth", netWorth(accounts));
        return "finance/overview :: transferResponse";
    }

    static BigDecimal netWorth(List<Account> accounts) {
        return accounts.stream()
                .map(a -> a.liability() ? a.balance().negate() : a.balance())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
