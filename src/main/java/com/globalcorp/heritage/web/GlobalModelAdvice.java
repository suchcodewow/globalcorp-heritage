package com.globalcorp.heritage.web;

import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.globalcorp.heritage.auth.CurrentUser;
import com.globalcorp.heritage.retail.Cart;
import com.globalcorp.heritage.theme.ActiveTheme;
import com.globalcorp.heritage.theme.ThemeSelection;
import com.globalcorp.heritage.theme.ThemeService;

import jakarta.servlet.http.HttpServletRequest;

/** Attributes every page template can rely on: theme, brand, user, and the current path. */
@ControllerAdvice
public class GlobalModelAdvice {

    private final ThemeService themes;
    private final BrandProperties brand;

    public GlobalModelAdvice(ThemeService themes, BrandProperties brand) {
        this.themes = themes;
        this.brand = brand;
    }

    @ModelAttribute("theme")
    public ActiveTheme theme(HttpServletRequest request) {
        return themes.resolve(ThemeSelection.from(request.getSession(false)));
    }

    @ModelAttribute("themeService")
    public ThemeService themeService() {
        return themes;
    }

    @ModelAttribute("brand")
    public BrandProperties brand() {
        return brand;
    }

    @ModelAttribute("user")
    public CurrentUser user(HttpServletRequest request) {
        return CurrentUser.from(request.getSession(false));
    }

    @ModelAttribute("cartCount")
    public int cartCount(HttpServletRequest request) {
        return Cart.peek(request.getSession(false)).count();
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    /** The same attributes, for views Spring renders outside normal handler methods (errors). */
    public Map<String, Object> commonAttributes(HttpServletRequest request) {
        Map<String, Object> model = new HashMap<>();
        model.put("theme", theme(request));
        model.put("themeService", themes);
        model.put("brand", brand);
        model.put("currentPath", currentPath(request));
        model.put("cartCount", cartCount(request));
        CurrentUser user = user(request);
        if (user != null) {
            model.put("user", user);
        }
        return model;
    }
}
