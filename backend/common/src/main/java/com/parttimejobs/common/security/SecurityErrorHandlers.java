package com.parttimejobs.common.security;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;

import java.io.IOException;

/**
 * JSON error bodies shared by the servlet services.
 *
 * <p>Spring Security routes two very different failures through the same
 * {@link AccessDeniedHandler}: a missing/invalid CSRF token and a genuine role
 * check. Returning one generic message for both is confusing — the browser
 * shows "you do not have permission" when the real problem is a stale page.
 * This class keeps them apart:
 *
 * <ul>
 *   <li>CSRF failure → 403 with {@code "code":"CSRF"} and a message telling the
 *       user to reload. The React client also retries once automatically.</li>
 *   <li>Role failure → 403 with {@code "code":"FORBIDDEN"}.</li>
 * </ul>
 *
 * A CSRF failure is also logged at WARN because it is the one 403 that is
 * usually not the user's fault, and it is invisible in the browser network tab
 * apart from the status code.
 */
public final class SecurityErrorHandlers {

    private static final Logger log = LoggerFactory.getLogger(SecurityErrorHandlers.class);

    private SecurityErrorHandlers() {
    }

    /** 401 for anonymous / expired-token requests. */
    public static AuthenticationEntryPoint unauthorized() {
        return (request, response, authException) ->
                write(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "UNAUTHORIZED",
                        "Please log in", null);
    }

    /** 403 that distinguishes a stale CSRF token from a missing role. */
    public static AccessDeniedHandler forbidden() {
        return (request, response, accessDeniedException) -> {
            if (accessDeniedException instanceof CsrfException) {
                log.warn("CSRF token rejected for {} {} ({}). Reloading the page in the browser fixes this.",
                        request.getMethod(), request.getRequestURI(), accessDeniedException.getMessage());
                write(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden", "CSRF",
                        "Your security token expired. Please reload the page and try again.", null);
            } else {
                String role = callerRole();
                log.info("Access denied for {} {}: authenticated role {} is not allowed here",
                        request.getMethod(), request.getRequestURI(), role == null ? "unknown" : role);
                write(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden", "FORBIDDEN",
                        "You do not have permission to do that", role);
            }
        };
    }

    /**
     * The role of the caller, when a valid JWT produced one. The SPA uses this
     * to explain the failure ("signed in as an employer") and to re-sync a stale
     * tab whose token was replaced by a login in another tab.
     */
    private static String callerRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthUser user
                && user.getRole() != null) {
            return user.getRole().name();
        }
        return null;
    }

    private static void write(HttpServletResponse response, int status, String error,
                              String code, String message, String role) throws IOException {
        StringBuilder json = new StringBuilder()
                .append("{\"status\":").append(status)
                .append(",\"error\":\"").append(error)
                .append("\",\"code\":\"").append(code).append('"');
        if (role != null) {
            json.append(",\"role\":\"").append(role).append('"');
        }
        json.append(",\"message\":\"").append(message).append("\"}");

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(json.toString());
    }
}
