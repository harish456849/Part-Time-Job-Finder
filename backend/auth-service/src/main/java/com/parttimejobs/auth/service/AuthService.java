package com.parttimejobs.auth.service;

import com.parttimejobs.auth.dto.AuthResponse;
import com.parttimejobs.auth.dto.LoginRequest;
import com.parttimejobs.auth.dto.RegisterRequest;
import com.parttimejobs.auth.dto.UserResponse;
import com.parttimejobs.auth.model.AppUser;
import com.parttimejobs.auth.repository.UserRepository;
import com.parttimejobs.common.exception.ConflictException;
import com.parttimejobs.common.model.Role;
import com.parttimejobs.common.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new IllegalArgumentException("You cannot register as an admin");
        }

        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        AppUser user = new AppUser();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setEnabled(true);
        userRepository.save(user);

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));

        AppUser user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ConflictException("Account not found"));
        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        AppUser user = userRepository.findById(userId)
                .filter(AppUser::isEnabled)
                .orElseThrow(() -> new BadCredentialsException("Please log in again"));
        return UserResponse.from(user);
    }

    private AuthResponse buildAuthResponse(AppUser user) {
        String token = jwtService.generateToken(
                user.getId(), user.getName(), user.getEmail(), user.getRole());
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationMinutes() * 60,
                UserResponse.from(user)
        );
    }
}
