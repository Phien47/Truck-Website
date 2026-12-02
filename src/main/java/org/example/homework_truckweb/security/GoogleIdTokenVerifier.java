package org.example.homework_truckweb.security;

import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

@Component
public class GoogleIdTokenVerifier {
  public record GoogleIdentity(String email, String name) {}

  private final JwtDecoder decoder;

  public GoogleIdTokenVerifier(JwtDecoder googleJwtDecoder) {
    decoder = googleJwtDecoder;
  }

  public GoogleIdentity verify(String credential) {
    Jwt jwt;
    try {
      jwt = decoder.decode(credential);
    } catch (JwtException exception) {
      throw invalidCredential();
    }

    String email = jwt.getClaimAsString("email");
    String subject = jwt.getSubject();
    Boolean emailVerified = jwt.getClaimAsBoolean("email_verified");
    if (subject == null
        || subject.isBlank()
        || email == null
        || email.isBlank()
        || !email.contains("@")
        || !Boolean.TRUE.equals(emailVerified)) {
      throw invalidCredential();
    }

    return new GoogleIdentity(email, jwt.getClaimAsString("name"));
  }

  private AppException invalidCredential() {
    return new AppException(ErrorCode.UNAUTHORIZED, "Invalid Google sign-in credential");
  }
}
