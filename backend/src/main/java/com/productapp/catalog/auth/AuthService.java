package com.productapp.catalog.auth;

import com.productapp.catalog.common.ApiException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    private static final Logger log = LogManager.getLogger(AuthService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Duration ttl;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
            @Value("${app.jwt.ttl}") Duration ttl) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.ttl = ttl;
    }

    public void register(Credentials credentials) {
        String username = normalize(credentials.username());
        if (users.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "Username is already taken");
        }
        users.save(new AppUser(username, passwordEncoder.encode(credentials.password())));
        log.info("Registered user {}", username);
    }

    public TokenResponse login(Credentials credentials) {
        String username = normalize(credentials.username());
        AppUser user = users.findByUsername(username)
                .filter(u -> passwordEncoder.matches(credentials.password(), u.getPasswordHash()))
                .orElseThrow(() -> {
                    log.warn("Failed login for {}", username);
                    // same message for unknown user and wrong password
                    return new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
                });

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, ttl.toSeconds());
    }

    private static String normalize(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
