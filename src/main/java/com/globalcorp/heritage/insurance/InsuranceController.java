package com.globalcorp.heritage.insurance;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.globalcorp.heritage.auth.CurrentUser;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimRequest;
import com.globalcorp.heritage.insurance.InsuranceModels.Policy;

@Controller
@RequestMapping("/insurance")
public class InsuranceController {

    private final InsuranceClient insurance;

    public InsuranceController(InsuranceClient insurance) {
        this.insurance = insurance;
    }

    @GetMapping
    public String overview(@SessionAttribute("gc.currentUser") CurrentUser user, Model model) {
        populate(user, model);
        return "insurance/overview";
    }

    /** htmx endpoint: files the claim and re-renders the claims panel. */
    @PostMapping("/claims")
    public String fileClaim(@SessionAttribute("gc.currentUser") CurrentUser user,
                            @RequestParam String policyId,
                            @RequestParam(defaultValue = "") String description,
                            @RequestParam(required = false) BigDecimal amount,
                            Model model) {
        model.addAttribute("result", insurance.fileClaim(user.username(), new ClaimRequest(policyId, description, amount)));
        populate(user, model);
        return "insurance/overview :: claimsPanel";
    }

    private void populate(CurrentUser user, Model model) {
        List<Policy> policies = insurance.policies(user.username());
        Map<String, Policy> byId = policies.stream().collect(Collectors.toMap(Policy::id, Function.identity()));
        model.addAttribute("policies", policies);
        model.addAttribute("policiesById", byId);
        model.addAttribute("claims", insurance.claims(user.username()));
        model.addAttribute("monthlyTotal", policies.stream().map(Policy::monthlyPremium)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
