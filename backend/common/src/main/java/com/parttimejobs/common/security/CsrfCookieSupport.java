package com.parttimejobs.common.security;

import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.util.StringUtils;

/**
 * Builds the shared XSRF-TOKEN / X-XSRF-TOKEN double-submit repository used by
 * every servlet service behind the gateway.
 *
 * <p>SameSite/secure are configurable because a production SPA can live on a
 * different site from the API (for example a Render Static Site plus a Render
 * Web Service on separate onrender.com subdomains). In that case the cookie
 * must be {@code SameSite=None; Secure} to be sent on credentialed fetch calls.
 * Local development keeps the browser default ({@code Lax}, not secure).</p>
 */
public final class CsrfCookieSupport {

    private CsrfCookieSupport() {
    }

    public static CookieCsrfTokenRepository repository(String sameSite, boolean secure) {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookiePath("/");

        String normalizedSameSite = StringUtils.hasText(sameSite) ? sameSite.trim() : "";
        // SameSite=None is ignored by browsers unless the cookie is also Secure.
        boolean secureCookie = secure || "None".equalsIgnoreCase(normalizedSameSite);

        if (!normalizedSameSite.isEmpty() || secureCookie) {
            repository.setCookieCustomizer(cookie -> {
                if (!normalizedSameSite.isEmpty()) {
                    cookie.sameSite(normalizedSameSite);
                }
                if (secureCookie) {
                    cookie.secure(true);
                }
            });
        }
        return repository;
    }
}
