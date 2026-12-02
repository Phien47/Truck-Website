package org.example.homework_truckweb.api;

import jakarta.validation.Valid;
import java.util.*;
import org.example.homework_truckweb.api.dto.RegisterRequest;
import org.example.homework_truckweb.api.dto.UserResponse;
import org.example.homework_truckweb.api.dto.UserUpdateRequest;
import org.example.homework_truckweb.api.dto.UserSalaryResponse;
import org.example.homework_truckweb.api.dto.UserSalaryUpdateRequest;
import org.example.homework_truckweb.api.dto.UserProfileResponse;
import org.example.homework_truckweb.api.dto.UserProfileUpdateRequest;
import org.example.homework_truckweb.api.dto.DriverAvailabilityRequest;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.mapper.UserMapper;
import org.example.homework_truckweb.repository.UserRepository;
import org.example.homework_truckweb.repository.QueryDslReadRepository;
import org.example.homework_truckweb.service.AuthService;
import org.example.homework_truckweb.security.AuthenticatedUser;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
  final UserRepository users;
  final AuthService auth;
  private final QueryDslReadRepository readRepository;
  private final UserMapper mapper;

  public UserController(
      UserRepository u,
      AuthService a,
      QueryDslReadRepository readRepository,
      UserMapper mapper) {
    users = u;
    auth = a;
    this.readRepository = readRepository;
    this.mapper = mapper;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('USER_READ')")
  Page<UserResponse> all(Pageable pageable) {
    return readRepository.users(pageable).map(mapper::toResponse);
  }

  @GetMapping("/salaries")
  @PreAuthorize("hasAuthority('USER_SALARY_READ')")
  Page<UserSalaryResponse> salaries(Pageable pageable) {
    return readRepository.users(pageable)
        .map(user -> new UserSalaryResponse(user.getId(), user.getBaseSalary()));
  }

  @PostMapping
  @PreAuthorize("hasAuthority('USER_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  UserResponse create(@Valid @RequestBody RegisterRequest r) {
    return mapper.toResponse(auth.create(r));
  }

  @GetMapping("/me")
  UserProfileResponse profile(@AuthenticationPrincipal AuthenticatedUser principal) {
    AppUser user = currentUser(principal);
    return profileResponse(user);
  }

  @PatchMapping("/me/availability")
  UserProfileResponse updateAvailability(
      @AuthenticationPrincipal AuthenticatedUser principal,
      @Valid @RequestBody DriverAvailabilityRequest request) {
    AppUser user = currentUser(principal);
    if (user.getRole() != org.example.homework_truckweb.domain.Role.DRIVER) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only drivers can update online availability");
    }
    user.setOnline(request.online());
    return profileResponse(users.save(user));
  }

  @PatchMapping("/me")
  UserProfileResponse updateProfile(
      @AuthenticationPrincipal AuthenticatedUser principal,
      @Valid @RequestBody UserProfileUpdateRequest request) {
    AppUser user = currentUser(principal);
    String email = normalizeEmail(request.email());
    if (email != null && users.existsByEmailIgnoreCaseAndIdNot(email, user.getId())) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Email already exists");
    }
    user.setFullName(request.fullName().trim());
    user.setEmail(email);
    AppUser saved = users.save(user);
    return profileResponse(saved);
  }

  @PatchMapping("/{id}")
  @PreAuthorize("hasAuthority('USER_WRITE')")
  UserResponse update(@PathVariable UUID id, @RequestBody UserUpdateRequest r) {
    AppUser u =
        users
            .findById(id)
            .orElseThrow(
                () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + id));
    mapper.updateEntity(r, u);
    return mapper.toResponse(users.save(u));
  }

  @PatchMapping("/{id}/salary")
  @PreAuthorize("hasAuthority('USER_SALARY_WRITE')")
  UserSalaryResponse updateSalary(
      @PathVariable UUID id, @Valid @RequestBody UserSalaryUpdateRequest request) {
    AppUser user =
        users.findById(id)
            .orElseThrow(
                () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + id));
    user.setBaseSalary(request.baseSalary());
    users.save(user);
    return new UserSalaryResponse(user.getId(), user.getBaseSalary());
  }

  private AppUser currentUser(AuthenticatedUser principal) {
    return users.findById(principal.userId())
        .orElseThrow(
            () ->
                new AppException(
                    ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + principal.userId()));
  }

  private String normalizeEmail(String email) {
    return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
  }

  private UserProfileResponse profileResponse(AppUser user) {
    return new UserProfileResponse(user.getFullName(), user.getEmail(), user.isOnline());
  }
}
