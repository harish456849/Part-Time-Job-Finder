package com.parttimejobs.common.security;

import feign.RequestInterceptor;
import feign.RequestTemplate;

/**
 * Adds the shared internal token to every Feign request so the downstream
 * service's {@link InternalRequestFilter} accepts it.
 */
public class InternalTokenInterceptor implements RequestInterceptor {

    private final String token;

    public InternalTokenInterceptor(String token) {
        this.token = token;
    }

    @Override
    public void apply(RequestTemplate template) {
        template.header(InternalRequestFilter.HEADER, token);
    }
}
