package com.academic.system.gateway.filter;

import com.academic.system.gateway.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AuthenticationFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private GatewayFilterChain chain;

    private RouteValidator routeValidator;
    private ObjectMapper objectMapper;
    private AuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        routeValidator = new RouteValidator();
        objectMapper = new ObjectMapper();
        filter = new AuthenticationFilter(routeValidator, jwtUtil, objectMapper);
    }

    @Test
    @DisplayName("Debe dejar pasar la petición sin validar JWT en rutas públicas")
    void apply_ShouldAllowRequest_WhenEndpointIsOpen() {
        MockServerHttpRequest request = MockServerHttpRequest
                .post("/api/auth/login")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(chain.filter(exchange)).thenReturn(Mono.empty());

        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(exchange);
        verifyNoInteractions(jwtUtil);
    }

    @Test
    @DisplayName("Debe retornar (Unauthorized 401) cuando falte el " +
            "encabezado Authorization en una ruta protegida")
    void apply_ShouldReturnUnauthorized_WhenAuthorizationHeaderIsMissing() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/students")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(chain, never()).filter(any());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    @DisplayName("Debe retornar (Unauthorized 401) cuando el " +
            "encabezado Authorization no tenga formato Bearer")
    void apply_ShouldReturnUnauthorized_WhenAuthorizationHeaderIsNotBearer() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/students")
                .header(HttpHeaders.AUTHORIZATION, "Basic abc123")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(chain, never()).filter(any());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    @DisplayName("Debe retornar (Unauthorized 401) cuando el token JWT sea inválido")
    void apply_ShouldReturnUnauthorized_WhenTokenIsInvalid() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/students")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(jwtUtil.isTokenValid("invalid-token")).thenReturn(false);

        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(jwtUtil, times(1)).isTokenValid("invalid-token");
        verify(jwtUtil, never()).extractAllClaims(any());
        verify(chain, never()).filter(any());
    }

    @Test
    @DisplayName("Debe agregar (X-User-Email) y (X-User-Role) " +
            "y continuar cuando el token sea válido")
    void apply_ShouldMutateHeadersAndContinue_WhenTokenIsValid() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/students")
                .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("santiago_lopez@academia.com");
        when(claims.get("role", String.class)).thenReturn("ROLE_USER");
        when(jwtUtil.isTokenValid("valid-token")).thenReturn(true);
        when(jwtUtil.extractAllClaims("valid-token")).thenReturn(claims);
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());

        ArgumentCaptor<ServerWebExchange> exchangeCaptor = ArgumentCaptor
                .forClass(ServerWebExchange.class);

        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(exchangeCaptor.capture());
        HttpHeaders mutatedHeaders = exchangeCaptor.getValue().getRequest().getHeaders();

        assertThat(mutatedHeaders.getFirst("X-User-Email"))
                .isEqualTo("santiago_lopez@academia.com");

        assertThat(mutatedHeaders.getFirst("X-User-Role"))
                .isEqualTo("ROLE_USER");
    }
}
