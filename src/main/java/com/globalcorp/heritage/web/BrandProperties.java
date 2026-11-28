package com.globalcorp.heritage.web;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Company name and tagline, so the same UI can be re-branded without code changes. */
@ConfigurationProperties(prefix = "globalcorp.brand")
public record BrandProperties(String name, String tagline) {
}
