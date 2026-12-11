package com.libraflow.userservice.service;

import com.libraflow.userservice.dto.AuthDtos.AuthResponse;
import com.libraflow.userservice.dto.AuthDtos.LoginRequest;
import com.libraflow.userservice.dto.AuthDtos.RegisterRequest;
import com.libraflow.userservice.dto.AuthDtos.UserResponse;
import com.libraflow.userservice.entity.UserAccount;
import com.libraflow.userservice.entity.UserRole;
import com.libraflow.userservice.exception.EmailAlreadyRegisteredException;
import com.libraflow.userservice.exception.InvalidCredentialsException;
import com.libraflow.userservice.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final long tokenTtlSeconds;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                       @Value("${app.security.jwt.ttl-seconds:3600}") long tokenTtlSeconds) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.tokenTtlSeconds = tokenTtlSeconds;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        return issueToken(createAccount(request));
    }

    @Transactional
    public UserResponse createUser(RegisterRequest request) {
        return UserResponse.from(createAccount(request));
    }

    private UserAccount createAccount(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        return users.save(new UserAccount(request.fullName().strip(), email,
                passwordEncoder.encode(request.password())));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        UserAccount user = users.findByEmail(email)
                .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return issueToken(user);
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(String email) {
        return users.findByEmail(normalizeEmail(email))
                .map(UserResponse::from)
                .orElseThrow(InvalidCredentialsException::new);
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> findUsers(String query, UserRole role, int page, int size) {
        validatePage(page, size);
        String normalizedQuery = query == null || query.isBlank() ? null : query.strip();
        return users.search(normalizedQuery, role, PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt"))).map(UserResponse::from);
    }

    @Transactional(readOnly = true)
    public UserStats userStats() {
        Instant monthStart = YearMonth.now(ZoneOffset.UTC).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return new UserStats(users.count(), users.countByRole(UserRole.ADMIN),
                users.countByCreatedAtGreaterThanEqual(monthStart));
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        }
    }

    public record UserStats(long totalUsers, long administrators, long newThisMonth) { }

    private AuthResponse issueToken(UserAccount user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("libraflow-user-service")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(tokenTtlSeconds))
                .subject(user.getEmail())
                .claim("role", user.getRole().name())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AuthResponse(token, "Bearer", tokenTtlSeconds, UserResponse.from(user));
    }

    static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
