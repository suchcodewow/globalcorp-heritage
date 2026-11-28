package com.globalcorp.heritage.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;

/**
 * When a backend microservice is down or erroring, show a branded "temporarily unavailable"
 * page instead of a stack trace. Handy for demoing failed deployments and rollbacks.
 */
@ControllerAdvice
public class ServiceErrorAdvice {

    private static final Logger log = LoggerFactory.getLogger(ServiceErrorAdvice.class);

    private final GlobalModelAdvice common;

    public ServiceErrorAdvice(GlobalModelAdvice common) {
        this.common = common;
    }

    @ExceptionHandler(RestClientException.class)
    public ModelAndView serviceUnavailable(RestClientException ex, HttpServletRequest request) {
        log.warn("Backend service call failed: {}", ex.getMessage());
        return new ModelAndView("error/service", common.commonAttributes(request), HttpStatus.SERVICE_UNAVAILABLE);
    }
}
