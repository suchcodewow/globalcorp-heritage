package com.globalcorp.heritage.theme;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;

@Controller
public class ThemeController {

    private final ThemeService themes;

    public ThemeController(ThemeService themes) {
        this.themes = themes;
    }

    @GetMapping("/settings/appearance")
    public String appearance(HttpSession session, Model model) {
        ThemeSelection selection = ThemeSelection.from(session);
        model.addAttribute("fontsChoice", selection == null ? null : selection.fontsId());
        return "settings/appearance";
    }

    @PostMapping("/settings/appearance")
    public String update(@RequestParam(required = false) String theme,
                         @RequestParam(required = false) String fonts,
                         HttpSession session,
                         RedirectAttributes redirect) {
        if (!themes.userSwitchAllowed()) {
            redirect.addFlashAttribute("flashError", "Appearance is managed by your administrator.");
            return "redirect:/settings/appearance";
        }
        String themeId = themes.isKnownTheme(theme) ? theme : null;
        // An empty fonts value means "use the theme's default font set".
        String fontsId = themes.isKnownFontSet(fonts) ? fonts : null;
        new ThemeSelection(themeId, fontsId).saveTo(session);
        redirect.addFlashAttribute("flashSuccess", "Appearance updated.");
        return "redirect:/settings/appearance";
    }
}
