package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.example.homework_truckweb.api.dto.RegisterRequest;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.Role;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.repository.UserRepository;
import org.example.homework_truckweb.security.GoogleIdTokenVerifier;
import org.example.homework_truckweb.security.JwtTokenProvider;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {
  @Test
  void adminAccountCreationRejectsDriverRole() {
    AuthService service = new AuthService(null, null, null, null, null, null);
    RegisterRequest request =
        new RegisterRequest("driver", "long-password", "Driver", null, Role.DRIVER);

    assertThrows(AppException.class, () -> service.create(request));
  }

  @Test
  void googleLoginCreatesDriverForNewVerifiedGoogleIdentity() {
    UserRepository users = mock(UserRepository.class);
    PasswordEncoder encoder = mock(PasswordEncoder.class);
    JwtTokenProvider tokenProvider = mock(JwtTokenProvider.class);
    GoogleIdTokenVerifier verifier = mock(GoogleIdTokenVerifier.class);
    when(verifier.verify("google-credential"))
        .thenReturn(new GoogleIdTokenVerifier.GoogleIdentity("Driver@Example.com", "Google Driver"));
    when(users.findByEmailIgnoreCase("driver@example.com")).thenReturn(Optional.empty());
    when(encoder.encode(anyString())).thenReturn("encoded-password");
    when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
    when(tokenProvider.createToken(any(AppUser.class)))
        .thenReturn(
            new JwtTokenProvider.IssuedToken(
                "jwt", "token-id", Instant.now(), Instant.now().plusSeconds(3600)));

    AuthService service =
        new AuthService(users, encoder, tokenProvider, null, null, verifier);
    var response = service.googleLogin("google-credential");

    assertEquals("driver", response.username());
    assertEquals(Role.DRIVER, response.role());
    var savedUser = org.mockito.ArgumentCaptor.forClass(AppUser.class);
    verify(users).save(savedUser.capture());
    assertEquals("driver@example.com", savedUser.getValue().getEmail());
    assertEquals(Role.DRIVER, savedUser.getValue().getRole());
    assertEquals("Google Driver", savedUser.getValue().getFullName());
  }
}
