package com.academic.system.gateway.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import static org.assertj.core.api.Assertions.assertThat;

class RouteValidatorTest {

    private RouteValidator routeValidator;

    @BeforeEach
    void setUp() {
        routeValidator = new RouteValidator();
    }

    @Test
    @DisplayName("Debe retornar (false) para rutas públicas configuradas")
    void isSecured_ShouldReturnFalse_ForOpenEndpoints() {
        MockServerHttpRequest registerReq = MockServerHttpRequest.post(
                "/api/auth/register").build();
        MockServerHttpRequest loginReq = MockServerHttpRequest.post(
                "/api/auth/login").build();
        MockServerHttpRequest swaggerReq = MockServerHttpRequest.get(
                "/swagger-ui/index.html").build();
        MockServerHttpRequest docsReq = MockServerHttpRequest.get(
                "/v3/api-docs").build();
        MockServerHttpRequest eurekaReq = MockServerHttpRequest.get(
                "/eureka/apps").build();

        assertThat(routeValidator.isSecured.test(registerReq)).isFalse();
        assertThat(routeValidator.isSecured.test(loginReq)).isFalse();
        assertThat(routeValidator.isSecured.test(swaggerReq)).isFalse();
        assertThat(routeValidator.isSecured.test(docsReq)).isFalse();
        assertThat(routeValidator.isSecured.test(eurekaReq)).isFalse();
    }

    @Test
    @DisplayName("Debe retornar (true) para rutas protegidas")
    void isSecured_ShouldReturnTrue_ForProtectedEndpoints() {
        MockServerHttpRequest studentsReq = MockServerHttpRequest.get(
                "/api/students").build();

        boolean secured = routeValidator.isSecured.test(studentsReq);
        assertThat(secured).isTrue();
    }
}
