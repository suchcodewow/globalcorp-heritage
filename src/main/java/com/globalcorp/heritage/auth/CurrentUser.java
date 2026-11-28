package com.globalcorp.heritage.auth;

import java.io.Serializable;
import java.util.Locale;

import jakarta.servlet.http.HttpSession;

/**
 * The signed-in (demo) user. Login is intentionally fake: any username is accepted and the
 * password is ignored. The normalized username is the key every backend service uses to
 * find, or create on first sight, that user's data.
 */
public record CurrentUser(String username, String displayName) implements Serializable {

    static final String SESSION_KEY = "gc.currentUser";

    /** Lower-case and trimmed so "JDoe " and "jdoe" are the same customer everywhere. */
    public static String normalize(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    public static CurrentUser from(HttpSession session) {
        if (session == null) {
            return null;
        }
        return session.getAttribute(SESSION_KEY) instanceof CurrentUser u ? u : null;
    }

    public void saveTo(HttpSession session) {
        session.setAttribute(SESSION_KEY, this);
    }

    public String firstName() {
        int space = displayName.indexOf(' ');
        return space > 0 ? displayName.substring(0, space) : displayName;
    }

    public String initials() {
        String[] parts = displayName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.toString();
    }
}
