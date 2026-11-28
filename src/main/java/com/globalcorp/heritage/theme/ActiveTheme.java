package com.globalcorp.heritage.theme;

/**
 * The fully resolved theme for the current request, exposed to templates as {@code theme}.
 */
public record ActiveTheme(
        String id,
        String label,
        String colorMode,
        String fontsId,
        String headingFont,
        String bodyFont,
        String webFontUrl) {

    public String cssPath() {
        return "/themes/" + id + ".css";
    }

    public boolean dark() {
        return "dark".equalsIgnoreCase(colorMode);
    }

    /** Inline CSS custom properties applied to the root element. */
    public String rootStyle() {
        return "--gc-font-heading: " + headingFont + "; --gc-font-body: " + bodyFont + ";";
    }
}
