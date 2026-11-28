package com.globalcorp.heritage.insurance;

import java.util.List;

import com.globalcorp.heritage.insurance.InsuranceModels.Claim;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimRequest;
import com.globalcorp.heritage.insurance.InsuranceModels.ClaimResult;
import com.globalcorp.heritage.insurance.InsuranceModels.Policy;

/** Access to a customer's policies and claims, created on first request for unknown users. */
public interface InsuranceClient {

    List<Policy> policies(String username);

    /** Most recent first. */
    List<Claim> claims(String username);

    ClaimResult fileClaim(String username, ClaimRequest request);
}
