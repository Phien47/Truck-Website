package org.example.homework_truckweb.api;

import jakarta.validation.Valid;
import java.time.Duration;
import org.example.homework_truckweb.api.dto.LoginRequest;
import org.example.homework_truckweb.api.dto.DriverRegistrationRequest;
import org.example.homework_truckweb.api.dto.GoogleLoginRequest;
import org.example.homework_truckweb.api.dto.RegistrationOtpRequest;
import org.example.homework_truckweb.api.dto.RegistrationOtpResponse;
import org.example.homework_truckweb.api.dto.TokenResponse;
import org.example.homework_truckweb.api.dto.UserSessionResponse;
import org.example.homework_truckweb.domain.Role;
import org.example.homework_truckweb.security.AuthCookie;
import org.example.homework_truckweb.security.AuthenticatedUser;
import org.example.homework_truckweb.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  final AuthService service;
  private final long expirationMinutes;
  private final boolean secureCookie;

  public AuthController(
      AuthService s,
      @Value("${app.jwt.expiration-minutes}") long expirationMinutes,
      @Value("${app.cookie.secure:false}") boolean secureCookie) {
    service = s;
    this.expirationMinutes = expirationMinutes;
    this.secureCookie = secureCookie;
  }

  @PostMapping("/register/request-otp")
  ResponseEntity<RegistrationOtpResponse> requestRegistrationOtp(
      @Valid @RequestBody RegistrationOtpRequest request) {
    long expiresInMinutes = service.requestRegistrationOtp(request.email());
    return ResponseEntity.ok(new RegistrationOtpResponse(expiresInMinutes));
  }

  @PostMapping("/register")
  ResponseEntity<UserSessionResponse> register(@Valid @RequestBody DriverRegistrationRequest r) {
    return authenticatedResponse(service.register(r), HttpStatus.CREATED);
  }

  @PostMapping("/login")
  ResponseEntity<UserSessionResponse> login(@Valid @RequestBody LoginRequest r) {
    return authenticatedResponse(service.login(r), HttpStatus.OK);
  }

  @PostMapping("/google")
  ResponseEntity<UserSessionResponse> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
    return authenticatedResponse(service.googleLogin(request.credential()), HttpStatus.OK);
  }

  @GetMapping("/session")
  ResponseEntity<UserSessionResponse> session(Authentication authentication) {
    if (authentication == null
        || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    return ResponseEntity.ok(sessionResponse(user.username(), user.role()));
  }

  @PostMapping("/logout")
  ResponseEntity<Void> logout() {
    service.logout();
    return ResponseEntity.noContent()
        .header(
            HttpHeaders.SET_COOKIE,
            accessTokenCookie("", Duration.ZERO).toString())
        .build();
  }

  private ResponseEntity<UserSessionResponse> authenticatedResponse(
      TokenResponse tokenResponse, HttpStatus status) {
    ResponseCookie cookie =
        accessTokenCookie(tokenResponse.token(), Duration.ofMinutes(expirationMinutes));
    return ResponseEntity.status(status)
        .header(HttpHeaders.SET_COOKIE, cookie.toString())
        .body(sessionResponse(tokenResponse.username(), tokenResponse.role()));
  }

  private UserSessionResponse sessionResponse(String username, Role role) {
    return new UserSessionResponse(username, role, role.permissions());
  }

  private ResponseCookie accessTokenCookie(String token, Duration maxAge) {
    return ResponseCookie.from(AuthCookie.NAME, token)
        .httpOnly(true)
        .secure(secureCookie)
        .sameSite("Strict")
        .path("/api")
        .maxAge(maxAge)
        .build();
  }
}
