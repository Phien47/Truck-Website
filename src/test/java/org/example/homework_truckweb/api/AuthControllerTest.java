package org.example.homework_truckweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.when;

import org.example.homework_truckweb.api.dto.LoginRequest;
import org.example.homework_truckweb.api.dto.GoogleLoginRequest;
import org.example.homework_truckweb.api.dto.RegistrationOtpRequest;
import org.example.homework_truckweb.api.dto.TokenResponse;
import org.example.homework_truckweb.domain.Permission;
import org.example.homework_truckweb.domain.Role;
import org.example.homework_truckweb.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

class AuthControllerTest {
  private final AuthService service = mock(AuthService.class);
  private final AuthController controller = new AuthController(service, 480, false);

  @Test
  void loginSetsHttpOnlyCookieAndReturnsOnlySessionDetails() {
    when(service.login(new LoginRequest("alice", "password")))
        .thenReturn(new TokenResponse("secret-jwt", "alice", Role.ADMIN));

    var response = controller.login(new LoginRequest("alice", "password"));
    String cookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals("alice", response.getBody().username());
    assertEquals(Role.ADMIN, response.getBody().role());
    assertTrue(response.getBody().permissions().contains(Permission.USER_WRITE));
    assertTrue(cookie.contains("haulwise.accessToken=secret-jwt"));
    assertTrue(cookie.contains("HttpOnly"));
    assertTrue(cookie.contains("SameSite=Strict"));
    assertTrue(cookie.contains("Path=/api"));
    assertTrue(cookie.contains("Max-Age=28800"));
  }

  @Test
  void logoutExpiresAuthenticationCookie() {
    var response = controller.logout();
    String cookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);

    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    assertTrue(cookie.contains("haulwise.accessToken="));
    assertTrue(cookie.contains("Max-Age=0"));
    verify(service).logout();
  }

  @Test
  void registrationOtpRequestSendsCodeAndReturnsExpiry() {
    when(service.requestRegistrationOtp("driver@example.com")).thenReturn(10L);
    var response =
        controller.requestRegistrationOtp(new RegistrationOtpRequest("driver@example.com"));

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(10L, response.getBody().expiresInMinutes());
    verify(service).requestRegistrationOtp("driver@example.com");
  }

  @Test
  void googleLoginSetsSessionCookie() {
    when(service.googleLogin("google-credential"))
        .thenReturn(new TokenResponse("google-jwt", "google-user", Role.DRIVER));

    var response = controller.googleLogin(new GoogleLoginRequest("google-credential"));

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals("google-user", response.getBody().username());
    assertTrue(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("HttpOnly"));
    verify(service).googleLogin("google-credential");
  }
}
