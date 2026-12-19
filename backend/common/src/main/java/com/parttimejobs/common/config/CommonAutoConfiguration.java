package com.parttimejobs.common.config;

import com.parttimejobs.common.exception.GlobalExceptionHandler;
import com.parttimejobs.common.security.InternalRequestFilter;
import com.parttimejobs.common.security.InternalTokenInterceptor;
import com.parttimejobs.common.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;

/**
 * Shared beans for the servlet services (auth, job, application). The reactive
 * gateway deliberately does not depend on this module.
 */
@AutoConfiguration
@Import(GlobalExceptionHandler.class)
public class CommonAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtService jwtService(@Value("${app.jwt.secret}") String secret,
                                 @Value("${app.jwt.expiration-minutes:1440}") long expirationMinutes) {
        return new JwtService(secret, expirationMinutes);
    }

    @Bean
    public FilterRegistrationBean<InternalRequestFilter> internalRequestFilter(
            @Value("${app.internal.token:parttime-internal-dev-token}") String token) {
        FilterRegistrationBean<InternalRequestFilter> registration =
                new FilterRegistrationBean<>(new InternalRequestFilter(token));
        registration.addUrlPatterns("/internal/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    @Bean
    @ConditionalOnMissingBean
    public InternalTokenInterceptor internalTokenInterceptor(
            @Value("${app.internal.token:parttime-internal-dev-token}") String token) {
        return new InternalTokenInterceptor(token);
    }
}
