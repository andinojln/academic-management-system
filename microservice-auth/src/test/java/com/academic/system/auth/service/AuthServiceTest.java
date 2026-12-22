package com.academic.system.auth.service;

import com.academic.system.auth.dto.AuthResponse;
import com.academic.system.auth.dto.LoginRequest;
import com.academic.system.auth.dto.RegisterRequest;
import com.academic.system.auth.entity.Role;
import com.academic.system.auth.entity.User;
import com.academic.system.auth.exception.EmailAlreadyExistsException;
import com.academic.system.auth.repository.UserRepository;
import com.academic.system.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .firstName("Santiago")
                .lastName("López")
                .email("santiago_lopez@academia.com")
                .password("encodedPassword123")
                .role(Role.ROLE_USER)
                .build();
    }

    @Test
    @DisplayName("Debe registrar un usuario nuevo, encriptar la contraseña y retornar AuthResponse")
    void register_ShouldSaveUserAndReturnAuthResponse_WhenEmailIsAvailable() {
        RegisterRequest request = new RegisterRequest(
                "Santiago",
                "López",
                "santiago_lopez@academia.com",
                "userpassword123");

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("encodedPassword123");
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token-123");

        AuthResponse response = authService.register(request);

        assertThat(response)
                .isNotNull()
                .extracting(
                        AuthResponse::token,
                        AuthResponse::email,
                        AuthResponse::role
                )
                .containsExactly(
                        "jwt-token-123",
                        "santiago_lopez@academia.com",
                        "ROLE_USER");

        verify(userRepository, times(1))
                .existsByEmail("santiago_lopez@academia.com");

        verify(passwordEncoder, times(1))
                .encode("userpassword123");

        verify(userRepository, times(1)).save(any(User.class));
        verify(jwtService, times(1)).generateToken(any(User.class));
    }

    @Test
    @DisplayName("Debe lanzar (EmailAlreadyExistsException) cuando el email ya esté registrado")
    void register_ShouldThrowEmailAlreadyExistsException_WhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest(
                "Santiago",
                "López",
                "santiago_lopez@academia.com",
                "userpassword123");

        when(userRepository.existsByEmail(request.email())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, times(1))
                .existsByEmail("santiago_lopez@academia.com");

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    @DisplayName("Debe autenticar al usuario y devolver AuthResponse " +
            "cuando las credenciales sean válidas")
    void login_ShouldAuthenticateAndReturnAuthResponse_WhenCredentialsAreValid() {
        LoginRequest request = new LoginRequest(
                "santiago_lopez@academia.com",
                "userpassword123");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(mock(Authentication.class));

        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(testUser)).thenReturn("jwt-token-login");

        AuthResponse response = authService.login(request);

        assertThat(response)
                .isNotNull()
                .extracting(
                        AuthResponse::token,
                        AuthResponse::email,
                        AuthResponse::role
                )
                .containsExactly(
                        "jwt-token-login",
                        "santiago_lopez@academia.com",
                        "ROLE_USER");

        verify(authenticationManager, times(1))
                .authenticate(any(UsernamePasswordAuthenticationToken.class));

        verify(userRepository, times(1))
                .findByEmail("santiago_lopez@academia.com");

        verify(jwtService, times(1)).generateToken(testUser);
    }

    @Test
    @DisplayName("Debe lanzar (BadCredentialsException) y no generar " +
            "un token cuando las credenciales sean inválidas")
    void login_ShouldThrowBadCredentialsException_WhenCredentialsAreInvalid() {
        LoginRequest request = new LoginRequest(
                "santiago_lopez@academia.com",
                "wrongpassword");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Credenciales inválidas"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);

        verify(userRepository, never()).findByEmail(any());
        verifyNoInteractions(jwtService);
    }
}
