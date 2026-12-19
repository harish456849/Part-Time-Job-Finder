package com.parttimejobs.auth.security;

import com.parttimejobs.auth.model.AppUser;
import com.parttimejobs.auth.repository.UserRepository;
import com.parttimejobs.common.security.AuthUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * auth-service is the only service with access to the users table, so it is the
 * only one that can revoke an already-issued JWT immediately. This filter runs
 * right after JWT validation and rejects tokens whose account was deleted or
 * disabled.
 *
 * <p>job-service and application-service validate the signature/expiry locally
 * and do not know about this check; a revoked token can keep working there
 * until it expires. Keep JWT_EXPIRATION_MINUTES short if that matters.</p>
 */
public class ActiveUserFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;

    public ActiveUserFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/api/auth/login")
                || uri.startsWith("/api/auth/register")
                || uri.startsWith("/api/auth/csrf")
                || uri.startsWith("/internal/")
                || uri.startsWith("/error");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthUser principal) {
            AppUser user = principal.getId() == null
                    ? null
                    : userRepository.findById(principal.getId()).orElse(null);
            if (user == null || !user.isEnabled()) {
                SecurityContextHolder.clearContext();
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Please log in\"}");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
