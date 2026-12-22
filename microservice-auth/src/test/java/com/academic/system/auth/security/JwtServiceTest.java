package com.academic.system.auth.security;

import com.academic.system.auth.entity.Role;
import com.academic.system.auth.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import io.jsonwebtoken.Jwts;

import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private JwtService jwtService;
    private User testUser;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();

        SecretKey key = Jwts.SIG.HS256.key().build();
        String base64Secret = Encoders.BASE64.encode(key.getEncoded());

        ReflectionTestUtils.setField(jwtService, "secretKey", base64Secret);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 3_600_000L);

        testUser = User.builder()
                .id(1L)
                .email("santiago_lopez@academia.com")
                .password("encodedPassword123")
                .role(Role.ROLE_USER)
                .build();
    }

    @Test
    @DisplayName("Debe generar el token con username, role y userId en los claims")
    void generateToken_ShouldIncludeUsernameAndExtraClaims() {
        String token = jwtService.generateToken(testUser);
        Claims claims = jwtService.extractClaim(token, Function.identity());

        assertThat(token).isNotBlank();
        assertThat(claims.getSubject()).isEqualTo("santiago_lopez@academia.com");
        assertThat(claims.get("role", String.class)).isEqualTo("ROLE_USER");
        assertThat(claims.get("userId", Long.class)).isEqualTo(1L);
    }

    @Test
    @DisplayName("Debe retornar (true) cuando el token coincida con el usuario y no esté expirado")
    void isTokenValid_ShouldReturnTrue_WhenTokenMatchesUserAndIsNotExpired() {
        String token = jwtService.generateToken(testUser);
        UserDetails userDetails = buildUserDetails(
                "santiago_lopez@academia.com",
                "USER");

        boolean isValid = jwtService.isTokenValid(token, userDetails);

        assertThat(isValid).isTrue();
    }

    @Test
    @DisplayName("Debe retornar (false) cuando el username del token no coincida con el usuario")
    void isTokenValid_ShouldReturnFalse_WhenUsernameDoesNotMatch() {
        String token = jwtService.generateToken(testUser);
        UserDetails differentUser = buildUserDetails(
                "ana_alfonso@academia.com",
                "USER");

        boolean isValid = jwtService.isTokenValid(token, differentUser);

        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("Debe lanzar (ExpiredJwtException) al extraer username de un token expirado")
    void extractUsername_ShouldThrowExpiredJwtException_WhenTokenIsExpired() {
        JwtService expiredJwtService = new JwtService();
        SecretKey key = Jwts.SIG.HS256.key().build();

        ReflectionTestUtils.setField(
                expiredJwtService,
                "secretKey",
                Encoders.BASE64.encode(key.getEncoded()));

        ReflectionTestUtils.setField(
                expiredJwtService,
                "jwtExpiration",
                -5_000L);

        String expiredToken = expiredJwtService.generateToken(testUser);

        assertThatThrownBy(() -> expiredJwtService.extractUsername(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }

    private UserDetails buildUserDetails(String username, String role) {
        return org.springframework.security.core.userdetails.User
                .withUsername(username)
                .password("encodedPassword123")
                .roles(role)
                .build();
    }
}
