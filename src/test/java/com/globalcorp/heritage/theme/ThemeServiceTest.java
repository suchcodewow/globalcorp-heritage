package com.globalcorp.heritage.theme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.globalcorp.heritage.theme.ThemeProperties.FontSet;
import com.globalcorp.heritage.theme.ThemeProperties.ThemeDefinition;

class ThemeServiceTest {

    private static final Map<String, FontSet> FONTS = new LinkedHashMap<>();
    private static final Map<String, ThemeDefinition> THEMES = new LinkedHashMap<>();

    static {
        FONTS.put("classic", new FontSet("Classic", "'Playfair Display', serif", "'Source Sans 3', sans-serif",
                "family=Playfair+Display"));
        FONTS.put("system", new FontSet("System", "system-ui", "system-ui", ""));
        THEMES.put("heritage", new ThemeDefinition("Heritage", "Navy", "light", "classic"));
        THEMES.put("midnight", new ThemeDefinition("Midnight", "Dark", "dark", "system"));
    }

    private static ThemeService service(String defaultTheme, String forceFonts, boolean userSwitch, boolean webFonts) {
        return new ThemeService(new ThemeProperties(defaultTheme, forceFonts, userSwitch, webFonts, THEMES, FONTS));
    }

    @Test
    void usesConfiguredDefaultTheme() {
        ActiveTheme t = service("midnight", "", true, true).resolve(null);
        assertThat(t.id()).isEqualTo("midnight");
        assertThat(t.dark()).isTrue();
        assertThat(t.cssPath()).isEqualTo("/themes/midnight.css");
    }

    @Test
    void unknownDefaultFallsBackToFirstTheme() {
        assertThat(service("nope", "", true, true).resolve(null).id()).isEqualTo("heritage");
    }

    @Test
    void userSelectionWinsWhenSwitchingAllowed() {
        ActiveTheme t = service("heritage", "", true, true).resolve(new ThemeSelection("midnight", "classic"));
        assertThat(t.id()).isEqualTo("midnight");
        assertThat(t.fontsId()).isEqualTo("classic");
    }

    @Test
    void userSelectionIgnoredWhenSwitchingDisabled() {
        ActiveTheme t = service("heritage", "", false, true).resolve(new ThemeSelection("midnight", "system"));
        assertThat(t.id()).isEqualTo("heritage");
        assertThat(t.fontsId()).isEqualTo("classic");
    }

    @Test
    void unknownUserSelectionIsIgnored() {
        ActiveTheme t = service("heritage", "", true, true).resolve(new ThemeSelection("hacked", "bogus"));
        assertThat(t.id()).isEqualTo("heritage");
        assertThat(t.fontsId()).isEqualTo("classic");
    }

    @Test
    void themeSuppliesDefaultFonts() {
        ActiveTheme t = service("midnight", "", true, true).resolve(null);
        assertThat(t.fontsId()).isEqualTo("system");
        assertThat(t.webFontUrl()).isNull();
    }

    @Test
    void forcedFontsOverrideThemeAndUser() {
        ActiveTheme t = service("midnight", "classic", true, true).resolve(new ThemeSelection(null, "system"));
        assertThat(t.fontsId()).isEqualTo("classic");
        assertThat(t.rootStyle()).contains("--gc-font-heading: 'Playfair Display', serif");
    }

    @Test
    void webFontUrlBuiltOnlyWhenEnabled() {
        assertThat(service("heritage", "", true, true).resolve(null).webFontUrl())
                .isEqualTo("https://fonts.googleapis.com/css2?family=Playfair+Display&display=swap");
        assertThat(service("heritage", "", true, false).resolve(null).webFontUrl()).isNull();
    }

    @Test
    void requiresAtLeastOneTheme() {
        assertThatThrownBy(() -> new ThemeService(new ThemeProperties("x", "", true, true, Map.of(), FONTS)))
                .isInstanceOf(IllegalStateException.class);
    }
}
