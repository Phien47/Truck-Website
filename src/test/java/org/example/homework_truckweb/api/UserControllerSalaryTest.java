package org.example.homework_truckweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.UserSalaryUpdateRequest;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.mapper.UserMapper;
import org.example.homework_truckweb.repository.UserRepository;
import org.junit.jupiter.api.Test;

class UserControllerSalaryTest {
  @Test
  void updatesBaseSalaryWithoutChangingOtherUserFields() {
    UUID userId = UUID.randomUUID();
    AppUser user = new AppUser();
    user.setUsername("employee");
    user.setFullName("Employee");
    UserRepository users = mock(UserRepository.class);
    when(users.findById(userId)).thenReturn(Optional.of(user));
    when(users.save(user)).thenReturn(user);
    UserController controller = new UserController(users, null, null, new UserMapper());

    var response = controller.updateSalary(
        userId, new UserSalaryUpdateRequest(new BigDecimal("2500.00")));

    assertEquals(new BigDecimal("2500.00"), response.baseSalary());
    assertEquals("employee", user.getUsername());
    assertEquals("Employee", user.getFullName());
    verify(users).save(user);
  }
}
