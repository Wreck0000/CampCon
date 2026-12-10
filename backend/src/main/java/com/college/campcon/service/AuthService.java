package com.college.campcon.service;

import com.college.campcon.dto.AuthResponse;
import com.college.campcon.dto.LoginRequest;
import com.college.campcon.dto.RegisterRequest;
import com.college.campcon.dto.UserResponse;
import com.college.campcon.entity.User;
import com.college.campcon.entity.UserRole;
import com.college.campcon.exception.ConflictException;
import com.college.campcon.repository.UserRepository;
import com.college.campcon.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email already registered");
        }

        UserRole requestedRole = request.role() != null ? request.role() : UserRole.STUDENT;

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .displayName(request.displayName().trim())
                .role(requestedRole)
                .branch(trimToNull(request.branch()))
                .semester(request.semester())
                .division(trimToNull(request.division()))
                .rollNo(trimToNull(request.rollNo()))
                .build();

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, toUserResponse(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, toUserResponse(user));
    }

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole() != null ? user.getRole() : UserRole.STUDENT,
                user.getBranch(),
                user.getSemester(),
                user.getDivision(),
                user.getRollNo(),
                user.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
