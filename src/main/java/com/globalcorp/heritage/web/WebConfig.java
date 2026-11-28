package com.globalcorp.heritage.web;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.globalcorp.heritage.auth.AuthInterceptor;
import com.globalcorp.heritage.theme.ThemeProperties;

@Configuration
@EnableConfigurationProperties({ThemeProperties.class, BrandProperties.class, ServiceProperties.class})
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns("/login", "/error", "/error/**", "/actuator/**",
                        "/webjars/**", "/css/**", "/js/**", "/img/**", "/themes/**", "/favicon.ico");
    }
}
