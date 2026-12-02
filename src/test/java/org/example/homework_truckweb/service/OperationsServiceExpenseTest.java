package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.ExpenseRequest;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.mapper.ExpenseMapper;
import org.example.homework_truckweb.repository.*;
import org.junit.jupiter.api.Test;

class OperationsServiceExpenseTest {
  @Test
  void rejectsExpenseWhenScheduleHasNotStarted() {
    Fixture fixture = new Fixture();

    AppException exception =
        assertThrows(
            AppException.class, () -> fixture.service.createExpense(fixture.request, "driver"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(fixture.expenses, never()).save(any());
  }

  @Test
  void rejectsExpenseWhenScheduleHasEnded() {
    Fixture fixture = new Fixture();
    when(fixture.schedule.getStartAt()).thenReturn(LocalDateTime.now().minusHours(1));
    when(fixture.schedule.getEndAt()).thenReturn(LocalDateTime.now());

    AppException exception =
        assertThrows(
            AppException.class, () -> fixture.service.createExpense(fixture.request, "driver"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(fixture.expenses, never()).save(any());
  }

  @Test
  void rejectsExpenseForTruckAssignedToAnotherDriver() {
    Fixture fixture = new Fixture();
    AppUser anotherDriver = mock(AppUser.class);
    when(anotherDriver.getId()).thenReturn(UUID.randomUUID());
    when(fixture.truck.getDriver()).thenReturn(anotherDriver);

    AppException exception =
        assertThrows(
            AppException.class, () -> fixture.service.createExpense(fixture.request, "driver"));

    assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
    verify(fixture.expenses, never()).save(any());
  }

  @Test
  void rejectsExpenseLinkedToAnotherDriversSchedule() {
    Fixture fixture = new Fixture();
    AppUser anotherDriver = mock(AppUser.class);
    when(anotherDriver.getId()).thenReturn(UUID.randomUUID());
    when(fixture.schedule.getDriver()).thenReturn(anotherDriver);

    AppException exception =
        assertThrows(
            AppException.class, () -> fixture.service.createExpense(fixture.request, "driver"));

    assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
    verify(fixture.expenses, never()).save(any());
  }

  @Test
  void allowsExpenseWhenScheduleIsRunning() {
    Fixture fixture = new Fixture();
    when(fixture.schedule.getStartAt()).thenReturn(LocalDateTime.now());
    when(fixture.schedule.getEndAt()).thenReturn(null);

    fixture.service.createExpense(fixture.request, "driver");

    verify(fixture.expenses).save(fixture.expense);
    verify(fixture.expenseMapper)
        .toEntity(
            fixture.request,
            fixture.truck,
            fixture.schedule,
            fixture.driver,
            fixture.expenseType);
  }

  private static class Fixture {
    private final UUID scheduleId = UUID.randomUUID();
    private final UUID truckId = UUID.randomUUID();
    private final UUID typeId = UUID.randomUUID();
    private final UUID driverId = UUID.randomUUID();
    private final AppUser driver = mock(AppUser.class);
    private final Truck truck = mock(Truck.class);
    private final Schedule schedule = mock(Schedule.class);
    private final ScheduleExpenseType expenseType = mock(ScheduleExpenseType.class);
    private final Expense expense = mock(Expense.class);
    private final ExpenseRepository expenses = mock(ExpenseRepository.class);
    private final ScheduleRepository schedules = mock(ScheduleRepository.class);
    private final TruckRepository trucks = mock(TruckRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ScheduleExpenseTypeRepository expenseTypes =
        mock(ScheduleExpenseTypeRepository.class);
    private final ExpenseMapper expenseMapper = mock(ExpenseMapper.class);
    private final ExpenseRequest request =
        new ExpenseRequest(truckId, scheduleId, BigDecimal.TEN, typeId, "Fuel");
    private final OperationsService service =
        new OperationsService(
            null,
            schedules,
            expenses,
            null,
            trucks,
            users,
            null,
            expenseTypes,
            null,
            null,
            expenseMapper,
            null);

    private Fixture() {
      when(driver.getRole()).thenReturn(Role.DRIVER);
      when(driver.getId()).thenReturn(driverId);
      when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
      when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
      when(trucks.findById(truckId)).thenReturn(Optional.of(truck));
      when(truck.getId()).thenReturn(truckId);
      when(truck.getDriver()).thenReturn(driver);
      when(schedule.getDriver()).thenReturn(driver);
      when(schedule.getTruck()).thenReturn(truck);
      when(expenseTypes.findById(typeId)).thenReturn(Optional.of(expenseType));
      when(expense.getTruck()).thenReturn(truck);
      when(expenseMapper.toEntity(request, truck, schedule, driver, expenseType))
          .thenReturn(expense);
      when(expenses.save(expense)).thenReturn(expense);
    }
  }
}
