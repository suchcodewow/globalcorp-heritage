package com.globalcorp.heritage.web;

import java.util.Map;

import org.springframework.boot.webmvc.autoconfigure.error.ErrorViewResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;

/** Renders 404/500/etc. with the active theme and branding instead of the default whitelabel page. */
@Component
public class ThemedErrorViewResolver implements ErrorViewResolver {

    private final GlobalModelAdvice common;

    public ThemedErrorViewResolver(GlobalModelAdvice common) {
        this.common = common;
    }

    @Override
    public ModelAndView resolveErrorView(HttpServletRequest request, HttpStatus status, Map<String, Object> errorModel) {
        Map<String, Object> model = common.commonAttributes(request);
        model.put("status", status.value());
        model.put("notFound", status == HttpStatus.NOT_FOUND);
        return new ModelAndView("error/general", model, status);
    }
}
