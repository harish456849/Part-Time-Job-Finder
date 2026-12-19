package com.parttimejobs.auth.controller;

import com.parttimejobs.auth.dto.AuthResponse;
import com.parttimejobs.auth.dto.LoginRequest;
import com.parttimejobs.auth.dto.RegisterRequest;
import com.parttimejobs.auth.dto.UserResponse;
import com.parttimejobs.auth.service.AuthService;
import com.parttimejobs.common.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Returns a CSRF token and (via the CsrfFilter) sets the XSRF-TOKEN cookie.
     * The SPA calls this before its first POST and sends the token back in
     * X-XSRF-TOKEN. The cookie is valid for every service behind the gateway.
     *
     * <p>{@code no-store} matters: a cached copy of this JSON would carry an old
     * token while the browser holds a newer cookie, and every POST would then
     * fail the CSRF check with a confusing 403.
     */
    @GetMapping("/csrf")
    public ResponseEntity<Map<String, String>> csrf(CsrfToken token) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Map.of("token", token.getToken()));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthUser user) {
        return authService.me(user.getId());
    }
}
