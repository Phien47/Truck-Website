package org.example.homework_truckweb.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.example.homework_truckweb.exception.AppException;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class GoogleIdTokenVerifierTest {
  private final JwtDecoder decoder = mock(JwtDecoder.class);
  private final GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier(decoder);

  @Test
  void verifyReturnsIdentityFromDecodedGoogleToken() {
    when(decoder.decode("credential")).thenReturn(validToken(true));

    var identity = verifier.verify("credential");

    assertEquals("driver@example.com", identity.email());
    assertEquals("Driver Example", identity.name());
  }

  @Test
  void verifyRejectsUnverifiedEmail() {
    when(decoder.decode("credential")).thenReturn(validToken(false));

    assertThrows(AppException.class, () -> verifier.verify("credential"));
  }

  private Jwt validToken(boolean emailVerified) {
    return Jwt.withTokenValue("credential")
        .header("alg", "RS256")
        .claim("sub", "google-subject")
        .claim("email", "driver@example.com")
        .claim("email_verified", emailVerified)
        .claim("name", "Driver Example")
        .audience(List.of("google-client-id"))
        .build();
  }
}
