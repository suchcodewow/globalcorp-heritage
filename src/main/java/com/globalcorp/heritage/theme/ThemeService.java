package com.globalcorp.heritage.theme;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.globalcorp.heritage.theme.ThemeProperties.FontSet;
import com.globalcorp.heritage.theme.ThemeProperties.ThemeDefinition;

/**
 * Resolves which theme and font set apply, in priority order:
 * <ol>
 *   <li>the user's selection (if user switching is enabled)</li>
 *   <li>{@code globalcorp.theme.default-theme}</li>
 *   <li>the first configured theme</li>
 * </ol>
 * Fonts: {@code force-fonts} wins, then the user's selection, then the theme's default font set.
 * Unknown ids always fall back safely, so a bad config or cookie never breaks a page.
 */
@Service
public class ThemeService {

    private static final FontSet FALLBACK_FONTS = new FontSet("System",
            "system-ui, sans-serif", "system-ui, sans-serif", "");

    private final ThemeProperties props;

    public ThemeService(ThemeProperties props) {
        if (props.themes().isEmpty()) {
            throw new IllegalStateException("globalcorp.theme.themes must define at least one theme");
        }
        this.props = props;
    }

    public Map<String, ThemeDefinition> themes() {
        return props.themes();
    }

    public Map<String, FontSet> fontSets() {
        return props.fonts();
    }

    public boolean userSwitchAllowed() {
        return props.allowUserSwitch();
    }

    public boolean fontsForced() {
        return StringUtils.hasText(props.forceFonts()) && props.fonts().containsKey(props.forceFonts());
    }

    public boolean isKnownTheme(String id) {
        return id != null && props.themes().containsKey(id);
    }

    public boolean isKnownFontSet(String id) {
        return id != null && props.fonts().containsKey(id);
    }

    public ActiveTheme resolve(ThemeSelection selection) {
        String themeId = pickTheme(selection);
        ThemeDefinition def = props.themes().get(themeId);

        String fontsId = pickFonts(selection, def);
        FontSet fonts = props.fonts().getOrDefault(fontsId, FALLBACK_FONTS);

        String webFontUrl = webFontUrl(fonts);

        String colorMode = "dark".equalsIgnoreCase(def.colorMode()) ? "dark" : "light";
        return new ActiveTheme(themeId, def.label(), colorMode, fontsId,
                fonts.heading(), fonts.body(), webFontUrl);
    }

    /** Google Fonts stylesheet URL for a font set, or null when web fonts are off or not needed. */
    public String webFontUrl(FontSet fonts) {
        if (!props.loadWebFonts() || fonts == null || !StringUtils.hasText(fonts.webFontQuery())) {
            return null;
        }
        return "https://fonts.googleapis.com/css2?" + fonts.webFontQuery() + "&display=swap";
    }

    private String pickTheme(ThemeSelection selection) {
        if (props.allowUserSwitch() && selection != null && isKnownTheme(selection.themeId())) {
            return selection.themeId();
        }
        if (isKnownTheme(props.defaultTheme())) {
            return props.defaultTheme();
        }
        return props.themes().keySet().iterator().next();
    }

    private String pickFonts(ThemeSelection selection, ThemeDefinition def) {
        if (fontsForced()) {
            return props.forceFonts();
        }
        if (props.allowUserSwitch() && selection != null && isKnownFontSet(selection.fontsId())) {
            return selection.fontsId();
        }
        return def.fonts();
    }
}
