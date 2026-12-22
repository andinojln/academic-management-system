package com.academic.system.gateway.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private SecretKey signingKey;
    private String base64Secret;

    @BeforeEach
    void setUp() {
        signingKey = Jwts.SIG.HS256.key().build();
        base64Secret = Encoders.BASE64.encode(signingKey.getEncoded());
        jwtUtil = new JwtUtil();

        ReflectionTestUtils.setField(jwtUtil, "secretKey", base64Secret);
    }

    @Test
    @DisplayName("Debe extraer todos los claims cuando el token sea válido")
    void extractAllClaims_ShouldReturnClaims_WhenTokenIsValid() {
        String token = buildToken(
                "santiago_lopez@academia.com",
                "ROLE_USER",
                3_600_000L,
                signingKey);

        Claims claims = jwtUtil.extractAllClaims(token);

        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo("santiago_lopez@academia.com");
        assertThat(claims.get("role", String.class)).isEqualTo("ROLE_USER");
    }

    @Test
    @DisplayName("Debe retornar (true) cuando el token sea válido")
    void isTokenValid_ShouldReturnTrue_WhenTokenIsValid() {
        String token = buildToken(
                "santiago_lopez@academia.com",
                "ROLE_USER",
                3_600_000L,
                signingKey);

        boolean valid = jwtUtil.isTokenValid(token);
        assertThat(valid).isTrue();
    }

    @Test
    @DisplayName("Debe retornar (false) cuando el token esté expirado")
    void isTokenValid_ShouldReturnFalse_WhenTokenIsExpired() {
        String expiredToken = buildToken(
                "santiago_lopez@academia.com",
                "ROLE_USER",
                -5_000L,
                signingKey);

        boolean valid = jwtUtil.isTokenValid(expiredToken);
        assertThat(valid).isFalse();
    }

    @Test
    @DisplayName("Debe retornar (false) cuando el token esté malformado o firmado con otra clave")
    void isTokenValid_ShouldReturnFalse_WhenTokenIsInvalid() {
        SecretKey otherKey = Jwts.SIG.HS256.key().build();

        String tokenWithWrongSignature = buildToken(
                "santiago_lopez@academia.com",
                "ROLE_USER",
                3_600_000L,
                otherKey);

        assertThat(jwtUtil.isTokenValid("token-invalido")).isFalse();
        assertThat(jwtUtil.isTokenValid(tokenWithWrongSignature)).isFalse();
    }

    @Test
    @DisplayName("Debe lanzar (ExpiredJwtException) al extraer claims de un token expirado")
    void extractAllClaims_ShouldThrowExpiredJwtException_WhenTokenIsExpired() {
        String expiredToken = buildToken(
                "santiago_lopez@academia.com",
                "ROLE_USER",
                -5_000L,
                signingKey);

        assertThatThrownBy(() -> jwtUtil.extractAllClaims(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }

    private String buildToken(String subject, String role, long expirationMs, SecretKey key) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(subject)
                .claim("role", role)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationMs))
                .signWith(Keys.hmacShaKeyFor(key.getEncoded()), Jwts.SIG.HS256)
                .compact();
    }
}
