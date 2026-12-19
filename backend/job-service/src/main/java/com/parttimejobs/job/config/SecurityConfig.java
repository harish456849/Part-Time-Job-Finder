package com.parttimejobs.job.config;

import com.parttimejobs.common.security.CsrfCookieSupport;
import com.parttimejobs.common.security.JwtAuthenticationFilter;
import com.parttimejobs.common.security.JwtService;
import com.parttimejobs.common.security.SecurityErrorHandlers;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtService jwtService;
    private final String csrfCookieSameSite;
    private final boolean csrfCookieSecure;

    public SecurityConfig(JwtService jwtService,
                          @Value("${app.csrf.cookie-same-site:Lax}") String csrfCookieSameSite,
                          @Value("${app.csrf.cookie-secure:false}") boolean csrfCookieSecure) {
        this.jwtService = jwtService;
        this.csrfCookieSameSite = csrfCookieSameSite;
        this.csrfCookieSecure = csrfCookieSecure;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CORS is handled once, at the gateway.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/error").permitAll()
                        // Protected by InternalRequestFilter instead of a JWT.
                        .requestMatchers("/internal/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/jobs/mine").hasAnyRole("POSTER", "ADMIN")

                        // Public catalogue
                        .requestMatchers(HttpMethod.GET, "/api/meta").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/jobs").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/jobs/*").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/jobs").hasAnyRole("POSTER", "ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(SecurityErrorHandlers.unauthorized())
                        .accessDeniedHandler(SecurityErrorHandlers.forbidden()))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private CookieCsrfTokenRepository csrfRepository() {
        return CsrfCookieSupport.repository(csrfCookieSameSite, csrfCookieSecure);
    }
}
