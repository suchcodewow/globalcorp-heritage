package com.globalcorp.heritage.theme;

import java.io.Serializable;

import jakarta.servlet.http.HttpSession;

/**
 * A user's theme/font choice, stored in the HTTP session. Either field may be null,
 * meaning "use the configured default".
 */
public record ThemeSelection(String themeId, String fontsId) implements Serializable {

    static final String SESSION_KEY = "gc.themeSelection";

    public static ThemeSelection from(HttpSession session) {
        if (session == null) {
            return null;
        }
        return session.getAttribute(SESSION_KEY) instanceof ThemeSelection s ? s : null;
    }

    public void saveTo(HttpSession session) {
        session.setAttribute(SESSION_KEY, this);
    }
}
