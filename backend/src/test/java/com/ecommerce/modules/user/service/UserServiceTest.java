package com.ecommerce.modules.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ecommerce.modules.user.dto.request.RegisterRequest;
import com.ecommerce.modules.user.exception.EmailAlreadyRegisteredException;
import com.ecommerce.modules.user.dto.request.LoginRequest;
import com.ecommerce.modules.user.dto.response.LoginResponse;
import com.ecommerce.modules.user.entity.User;
import com.ecommerce.modules.user.exception.InvalidCredentialsException;
import com.ecommerce.modules.user.mapper.UserMapper;
import com.ecommerce.modules.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private UserService userService;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("dummy-hash");
        userService.initDummyHash();
    }

    @Test
    void loginConEmailInexistenteIgualVerificaLaContrasena() {
        when(userRepository.findByEmailAndDeletedAtIsNull("noexiste@example.com"))
            .thenReturn(Optional.empty());
        LoginRequest request = new LoginRequest("noexiste@example.com", "Test1234!");

        assertThatThrownBy(() -> userService.login(request))
            .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches("Test1234!", "dummy-hash");
    }

    @Test
    void loginConContrasenaErronea() {
        User user = User.builder()
            .passwordHash("$2a$10$ficticio000000000000000000000000000000000000000000000")
            .build();

        when(userRepository.findByEmailAndDeletedAtIsNull("a@example.com"))
            .thenReturn(Optional.of(user));
        LoginRequest request = new LoginRequest("a@example.com", "Test1234!");

        when(passwordEncoder.matches("Test1234!", user.getPasswordHash()))
            .thenReturn(false);

        assertThatThrownBy(() -> userService.login(request))
            .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches(request.password(), user.getPasswordHash());
    }

    @Test
    void loginCorrectoDevuelveElTokenDelJwtService() {
        User user = User.builder()
            .passwordHash("hash-real")
            .build();

        when(userRepository.findByEmailAndDeletedAtIsNull("a@example.com"))
            .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Test1234!", "hash-real"))
            .thenReturn(true);
        when(jwtService.generateToken(user))
            .thenReturn("token-de-prueba");
        when(jwtService.getExpirationSeconds())
            .thenReturn(3600L);
        LoginRequest request = new LoginRequest("a@example.com", "Test1234!");

        LoginResponse response = userService.login(request);

        assertThat(response.accessToken()).isEqualTo("token-de-prueba");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
    }

    @Test
    void registerConEmailDuplicadoLanzaExcepcionYNoGuarda() {
        RegisterRequest request = new RegisterRequest("Test", "test@example.com", "Test1234!");

        when(userRepository.existsByEmailAndDeletedAtIsNull("test@example.com"))
            .thenReturn(true);

        assertThatThrownBy(() -> userService.register(request))
            .isInstanceOf(EmailAlreadyRegisteredException.class);

        verify(userRepository, never()).save(any());
    }
}
