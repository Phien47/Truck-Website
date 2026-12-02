package org.example.homework_truckweb.service;

import org.example.homework_truckweb.api.dto.LoginRequest;
import org.example.homework_truckweb.api.dto.DriverRegistrationRequest;
import org.example.homework_truckweb.api.dto.RegisterRequest;
import org.example.homework_truckweb.api.dto.TokenResponse;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.Role;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.mapper.UserMapper;
import org.example.homework_truckweb.repository.UserRepository;
import org.example.homework_truckweb.security.GoogleIdTokenVerifier;
import org.example.homework_truckweb.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class AuthService {
  private static final Logger log = LoggerFactory.getLogger(AuthService.class);
  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final JwtTokenProvider tokenProvider;
  private final UserMapper userMapper;
  private final RegistrationOtpService registrationOtpService;
  private final GoogleIdTokenVerifier googleIdTokenVerifier;

  public AuthService(
      UserRepository users,
      PasswordEncoder encoder,
      JwtTokenProvider tokenProvider,
      UserMapper userMapper,
      RegistrationOtpService registrationOtpService,
      GoogleIdTokenVerifier googleIdTokenVerifier) {
    this.users = users;
    this.encoder = encoder;
    this.tokenProvider = tokenProvider;
    this.userMapper = userMapper;
    this.registrationOtpService = registrationOtpService;
    this.googleIdTokenVerifier = googleIdTokenVerifier;
  }

  public long requestRegistrationOtp(String email) {
    return registrationOtpService.send(email);
  }

  public TokenResponse register(DriverRegistrationRequest request) {
    registrationOtpService.verify(request.email(), request.otp());
    AppUser user =
        createUser(
            request.username(),
            request.password(),
            request.fullName(),
            request.email(),
            Role.DRIVER);
    log.info(
        "Public registration completed. username={} role={}", user.getUsername(), user.getRole());
    return issueToken(user, "registration");
  }

  public AppUser create(RegisterRequest request) {
    if (!Set.of(Role.ACCOUNTANT, Role.MANAGER, Role.ADMIN).contains(request.role())) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Admin-created accounts must use an elevated role");
    }
    AppUser user = userMapper.toEntity(request, encoder.encode(request.password()));
    return saveNewUser(user);
  }

  private AppUser createUser(
      String username, String password, String fullName, String email, Role role) {
    AppUser user = new AppUser();
    user.setUsername(username);
    user.setPassword(encoder.encode(password));
    user.setFullName(fullName);
    user.setEmail(normalizeEmail(email));
    user.setRole(role);
    return saveNewUser(user);
  }

  private AppUser saveNewUser(AppUser user) {
    if (users.existsByUsername(user.getUsername())) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Username already exists");
    }
    if (user.getEmail() != null && users.existsByEmailIgnoreCase(user.getEmail())) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Email already exists");
    }
    AppUser savedUser = users.save(user);
    log.info(
        "User account created. username={} role={}", savedUser.getUsername(), savedUser.getRole());
    return savedUser;
  }

  private String normalizeEmail(String email) {
    return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
  }

  public TokenResponse login(LoginRequest request) {
    AppUser user =
        users
            .findByUsername(request.username())
            .orElseThrow(
                () -> new AppException(ErrorCode.UNAUTHORIZED, "Invalid username or password"));
    if (!user.isEnabled() || !encoder.matches(request.password(), user.getPassword())) {
      log.warn("Login rejected. username={}", request.username());
      throw new AppException(ErrorCode.UNAUTHORIZED, "Invalid username or password");
    }
    log.info("Login successful. username={} role={}", user.getUsername(), user.getRole());
    return issueToken(user, "login");
  }

  public TokenResponse googleLogin(String credential) {
    GoogleIdTokenVerifier.GoogleIdentity identity = googleIdTokenVerifier.verify(credential);
    String email = normalizeEmail(identity.email());
    AppUser user =
        users
            .findByEmailIgnoreCase(email)
            .orElseGet(() -> createGoogleDriver(identity, email));
    if (!user.isEnabled()) {
      throw new AppException(ErrorCode.UNAUTHORIZED, "This account is disabled");
    }
    log.info("Google login successful. username={} role={}", user.getUsername(), user.getRole());
    return issueToken(user, "google-login");
  }

  public void logout() {
    String username =
        SecurityContextHolder.getContext().getAuthentication() == null
            ? "anonymous"
            : SecurityContextHolder.getContext().getAuthentication().getName();
    SecurityContextHolder.clearContext();
    log.info("Stateless logout completed. username={}; authentication cookie cleared.", username);
  }

  private TokenResponse issueToken(AppUser user, String source) {
    JwtTokenProvider.IssuedToken token = tokenProvider.createToken(user);
    log.info(
        "Stateless JWT issued. username={} tokenId={} source={} expiresAt={}",
        user.getUsername(),
        token.tokenId(),
        source,
        token.expiresAt());
    return new TokenResponse(token.token(), user.getUsername(), user.getRole());
  }

  private AppUser createGoogleDriver(
      GoogleIdTokenVerifier.GoogleIdentity identity, String email) {
    String username = uniqueGoogleUsername(email);
    String name =
        identity.name() == null || identity.name().isBlank()
            ? email.substring(0, email.indexOf('@'))
            : identity.name().trim();
    if (name.length() > 200) {
      name = name.substring(0, 200);
    }
    return createUser(username, UUID.randomUUID().toString(), name, email, Role.DRIVER);
  }

  private String uniqueGoogleUsername(String email) {
    String localPart = email.substring(0, email.indexOf('@'));
    String base = localPart.replaceAll("[^A-Za-z0-9._-]", "_");
    if (base.isBlank()) {
      base = "google-user";
    }
    base = base.substring(0, Math.min(base.length(), 100));
    String username = base;
    while (users.existsByUsername(username)) {
      String suffix = "-" + UUID.randomUUID().toString().substring(0, 8);
      username = base.substring(0, Math.min(base.length(), 100 - suffix.length())) + suffix;
    }
    return username;
  }
}
