package com.globalcorp.heritage.auth;

import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Sends anyone without a session user to the login page. */
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (CurrentUser.from(request.getSession(false)) != null) {
            return true;
        }
        if ("true".equals(request.getHeader("HX-Request"))) {
            // htmx follows this header with a full-page navigation instead of swapping a fragment.
            response.setHeader("HX-Redirect", request.getContextPath() + "/login");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        } else {
            response.sendRedirect(request.getContextPath() + "/login");
        }
        return false;
    }
}
