package com.globalcorp.heritage.auth;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.globalcorp.heritage.theme.ThemeSelection;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class LoginController {

    static final int MAX_USERNAME = 64;

    private final DisplayNames displayNames;

    public LoginController(DisplayNames displayNames) {
        this.displayNames = displayNames;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (CurrentUser.from(session) != null) {
            return "redirect:/";
        }
        return "login";
    }

    /**
     * Demo login: any non-blank username works and the password is never checked.
     * Backend services create the customer's data the first time they see the username.
     */
    @PostMapping("/login")
    public String login(@RequestParam(defaultValue = "") String username,
                        @RequestParam(required = false) String password,
                        HttpServletRequest request,
                        Model model) {
        String normalized = CurrentUser.normalize(username);
        if (normalized.isEmpty() || normalized.length() > MAX_USERNAME
                || !normalized.matches("[a-z0-9._@-]+")) {
            model.addAttribute("loginError",
                    "Enter a username (letters, numbers, and . _ @ - only).");
            model.addAttribute("username", username);
            return "login";
        }

        // Prevent session fixation: drop any pre-login session, but keep the chosen appearance.
        HttpSession old = request.getSession(false);
        ThemeSelection appearance = ThemeSelection.from(old);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        if (appearance != null) {
            appearance.saveTo(session);
        }

        new CurrentUser(normalized, displayNames.forUsername(normalized)).saveTo(session);
        return "redirect:/";
    }

    /**
     * Ends the session but keeps the chosen appearance, so a presenter can switch between demo
     * personas without the skin snapping back to the default.
     */
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession old = request.getSession(false);
        ThemeSelection appearance = ThemeSelection.from(old);
        if (old != null) {
            old.invalidate();
        }
        if (appearance != null) {
            appearance.saveTo(request.getSession(true));
        }
        return "redirect:/login?signedOut";
    }
}
