package com.globalcorp.heritage.theme;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Theme and font catalog, bound from {@code globalcorp.theme.*}.
 *
 * <p>A theme is a skin (colors, radii, shadows) defined by {@code static/themes/<id>.css}.
 * A font set is a heading/body font pairing. Themes and font sets are independent, so any
 * theme can be combined with any font set.
 */
@ConfigurationProperties(prefix = "globalcorp.theme")
public record ThemeProperties(
        String defaultTheme,
        String forceFonts,
        boolean allowUserSwitch,
        boolean loadWebFonts,
        Map<String, ThemeDefinition> themes,
        Map<String, FontSet> fonts) {

    public ThemeProperties {
        themes = themes == null ? Map.of() : new LinkedHashMap<>(themes);
        fonts = fonts == null ? Map.of() : new LinkedHashMap<>(fonts);
    }

    /** A skin. {@code colorMode} is "light" or "dark" and drives Bootstrap's data-bs-theme. */
    public record ThemeDefinition(String label, String description, String colorMode, String fonts) {
    }

    /**
     * A font pairing. {@code webFontQuery} is the Google Fonts css2 query string
     * (everything after {@code ?}); leave it blank for locally installed or system fonts.
     */
    public record FontSet(String label, String heading, String body, String webFontQuery) {
    }
}
