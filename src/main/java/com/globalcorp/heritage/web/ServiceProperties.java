package com.globalcorp.heritage.web;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Backend service wiring, bound from {@code globalcorp.services.*}. The clients themselves
 * switch on {@code globalcorp.services.<name>.mode}; this record is for display and URLs.
 */
@ConfigurationProperties(prefix = "globalcorp.services")
public record ServiceProperties(Endpoint finance, Endpoint insurance, Endpoint retail) {

    public record Endpoint(String mode, String url) {
        public boolean stub() {
            return !"http".equalsIgnoreCase(mode);
        }
    }
}
