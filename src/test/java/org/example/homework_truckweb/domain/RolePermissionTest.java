package org.example.homework_truckweb.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.stream.Collectors;
import org.example.homework_truckweb.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;

class RolePermissionTest {
  @Test
  void adminPermissionsAreLimitedToTheAdminPolicy() {
    assertTrue(Role.ADMIN.hasPermission(Permission.USER_WRITE));
    assertTrue(Role.ADMIN.hasPermission(Permission.USER_SALARY_READ));
    assertTrue(Role.ADMIN.hasPermission(Permission.USER_SALARY_WRITE));
    assertTrue(Role.ADMIN.hasPermission(Permission.SCHEDULE_SALARY_WRITE));
    assertTrue(Role.ADMIN.hasPermission(Permission.DOCUMENT_UPLOAD));
    assertTrue(Role.ADMIN.hasPermission(Permission.INVENTORY_EVENT_WRITE));
    assertTrue(Role.ADMIN.hasPermission(Permission.TRUCK_DELETE));
    assertFalse(Role.ADMIN.hasPermission(Permission.EXPENSE_APPROVE));
    assertFalse(Role.ADMIN.hasPermission(Permission.EXPENSE_CREATE));
  }

  @Test
  void managerCanAssignTrucksAndApproveButCannotManageUsers() {
    assertTrue(Role.MANAGER.hasPermission(Permission.TRUCK_ASSIGN));
    assertTrue(Role.MANAGER.hasPermission(Permission.EXPENSE_APPROVE));
    assertTrue(Role.MANAGER.hasPermission(Permission.SCHEDULE_APPROVE));
    assertTrue(Role.MANAGER.hasPermission(Permission.SCHEDULE_SALARY_WRITE));
    assertTrue(Role.MANAGER.hasPermission(Permission.DOCUMENT_UPLOAD));
    assertFalse(Role.MANAGER.hasPermission(Permission.USER_WRITE));
    assertFalse(Role.MANAGER.hasPermission(Permission.INVENTORY_EVENT_WRITE));
    assertTrue(Role.MANAGER.hasPermission(Permission.USER_SALARY_READ));
    assertTrue(Role.MANAGER.hasPermission(Permission.USER_SALARY_WRITE));
  }

  @Test
  void accountantCanSubmitExpensesAndApproveSchedules() {
    assertTrue(Role.ACCOUNTANT.hasPermission(Permission.EXPENSE_SUBMIT));
    assertTrue(Role.ACCOUNTANT.hasPermission(Permission.SCHEDULE_APPROVE));
    assertTrue(Role.ACCOUNTANT.hasPermission(Permission.PAYROLL_ADVANCE_REVIEW));
    assertFalse(Role.ACCOUNTANT.hasPermission(Permission.EXPENSE_APPROVE));
    assertFalse(Role.ACCOUNTANT.hasPermission(Permission.USER_SALARY_READ));
    assertTrue(Role.ACCOUNTANT.hasPermission(Permission.INVENTORY_EVENT_WRITE));
  }

  @Test
  void driversCannotCreateOrSubmitSchedules() {
    assertFalse(Role.DRIVER.hasPermission(Permission.SCHEDULE_CREATE));
    assertFalse(Role.DRIVER.hasPermission(Permission.SCHEDULE_SUBMIT));
    assertFalse(Role.DRIVER.hasPermission(Permission.DOCUMENT_UPLOAD));
    assertTrue(Role.DRIVER.hasPermission(Permission.EXPENSE_CREATE));
    assertTrue(Role.DRIVER.hasPermission(Permission.TRUCK_READ_OWN));
    assertFalse(Role.DRIVER.hasPermission(Permission.USER_READ));
    assertFalse(Role.DRIVER.hasPermission(Permission.INVENTORY_WRITE));
    assertFalse(Role.DRIVER.hasPermission(Permission.INVENTORY_EVENT_WRITE));
    assertTrue(Role.DRIVER.hasPermission(Permission.PAYROLL_ADVANCE_SUBMIT));
    assertTrue(Role.DRIVER.hasPermission(Permission.PAYROLL_ADVANCE_READ_OWN));
    assertFalse(Role.DRIVER.hasPermission(Permission.PAYROLL_ADVANCE_REVIEW));
  }

  @Test
  void authenticatedUserExposesRolePermissionsAsSpringAuthorities() {
    var user = new AuthenticatedUser(UUID.randomUUID(), "driver", Role.DRIVER, true);
    var authorities =
        user.getAuthorities().stream()
            .map(authority -> authority.getAuthority())
            .collect(Collectors.toSet());

    assertTrue(authorities.contains("ROLE_DRIVER"));
    assertFalse(authorities.contains(Permission.SCHEDULE_CREATE.name()));
    assertFalse(authorities.contains(Permission.USER_WRITE.name()));
  }
}
