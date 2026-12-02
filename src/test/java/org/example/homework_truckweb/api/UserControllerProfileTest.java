package org.example.homework_truckweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.UserProfileUpdateRequest;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.Role;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.mapper.UserMapper;
import org.example.homework_truckweb.repository.QueryDslReadRepository;
import org.example.homework_truckweb.repository.UserRepository;
import org.example.homework_truckweb.security.AuthenticatedUser;
import org.example.homework_truckweb.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class UserControllerProfileTest {
  private final UserRepository users = mock(UserRepository.class);
  private final UserController controller =
      new UserController(users, mock(AuthService.class), mock(QueryDslReadRepository.class), mock(UserMapper.class));
  private final UUID userId = UUID.randomUUID();
  private final AuthenticatedUser principal =
      new AuthenticatedUser(userId, "driver", Role.DRIVER, true);

  @Test
  void returnsAndUpdatesTheAuthenticatedUsersNameAndEmail() {
    AppUser user = user();
    when(users.findById(userId)).thenReturn(Optional.of(user));
    when(users.existsByEmailIgnoreCaseAndIdNot("new@example.com", userId)).thenReturn(false);
    when(users.save(user)).thenReturn(user);

    var before = controller.profile(principal);
    var after =
        controller.updateProfile(
            principal, new UserProfileUpdateRequest("  New Driver  ", "New@Example.com"));

    assertEquals("Old Driver", before.fullName());
    assertEquals("old@example.com", before.email());
    assertEquals("New Driver", after.fullName());
    assertEquals("new@example.com", after.email());
  }

  @Test
  void rejectsAnEmailAlreadyOwnedByAnotherAccount() {
    AppUser user = user();
    when(users.findById(userId)).thenReturn(Optional.of(user));
    when(users.existsByEmailIgnoreCaseAndIdNot("other@example.com", userId)).thenReturn(true);

    assertThrows(
        AppException.class,
        () ->
            controller.updateProfile(
                principal, new UserProfileUpdateRequest("Driver", "other@example.com")));
  }

  @Test
  void driverCanChangeAvailabilityWithoutChangingAccountAccess() {
    AppUser user = user();
    when(users.findById(userId)).thenReturn(Optional.of(user));
    when(users.save(user)).thenReturn(user);

    var response =
        controller.updateAvailability(
            principal, new org.example.homework_truckweb.api.dto.DriverAvailabilityRequest(true));

    assertEquals(true, response.online());
    assertEquals(true, user.isEnabled());
  }

  @Test
  void nonDriverCannotChangeAvailability() {
    AppUser user = user();
    user.setRole(Role.MANAGER);
    when(users.findById(userId)).thenReturn(Optional.of(user));

    assertThrows(
        AppException.class,
        () ->
            controller.updateAvailability(
                principal,
                new org.example.homework_truckweb.api.dto.DriverAvailabilityRequest(true)));
  }

  private AppUser user() {
    AppUser user = new AppUser();
    ReflectionTestUtils.setField(user, "id", userId);
    user.setFullName("Old Driver");
    user.setEmail("old@example.com");
    user.setRole(Role.DRIVER);
    return user;
  }
}
