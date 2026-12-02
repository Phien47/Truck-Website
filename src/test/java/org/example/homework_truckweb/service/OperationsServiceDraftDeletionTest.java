package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.repository.*;
import org.junit.jupiter.api.Test;

class OperationsServiceDraftDeletionTest {
  @Test
  void deletesOwnScheduleDraftWithoutLinkedExpenses() {
    Fixture fixture = new Fixture();
    fixture.scheduleAsDraft();
    when(fixture.expenses.existsByScheduleId(fixture.scheduleId)).thenReturn(false);

    fixture.service.unsubmitSchedule(fixture.scheduleId, "driver");

    verify(fixture.schedules).delete(fixture.schedule);
  }

  @Test
  void refusesToDeleteScheduleDraftWithLinkedExpenses() {
    Fixture fixture = new Fixture();
    fixture.scheduleAsDraft();
    when(fixture.expenses.existsByScheduleId(fixture.scheduleId)).thenReturn(true);

    AppException exception =
        assertThrows(
            AppException.class,
            () -> fixture.service.unsubmitSchedule(fixture.scheduleId, "driver"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(fixture.schedules, never()).delete(any(Schedule.class));
  }

  @Test
  void refusesToDeleteAnotherDriversScheduleDraft() {
    Fixture fixture = new Fixture();
    fixture.scheduleAsDraft();
    when(fixture.otherDriver.getUsername()).thenReturn("another-driver");
    when(fixture.schedule.getDriver()).thenReturn(fixture.otherDriver);

    AppException exception =
        assertThrows(
            AppException.class,
            () -> fixture.service.unsubmitSchedule(fixture.scheduleId, "driver"));

    assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
    verify(fixture.schedules, never()).delete(any(Schedule.class));
  }

  @Test
  void deletesOwnExpenseDraft() {
    Fixture fixture = new Fixture();
    fixture.expenseAsDraft();

    fixture.service.unsubmitExpense(fixture.expenseId, "driver");

    verify(fixture.expenses).delete(fixture.expense);
  }

  @Test
  void refusesToDeleteSubmittedExpense() {
    Fixture fixture = new Fixture();
    fixture.expenseAsDraft();
    when(fixture.expense.getStatus()).thenReturn(ApprovalStatus.PENDING);

    AppException exception =
        assertThrows(
            AppException.class,
            () -> fixture.service.unsubmitExpense(fixture.expenseId, "driver"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(fixture.expenses, never()).delete(any(Expense.class));
  }

  private static class Fixture {
    private final UUID scheduleId = UUID.randomUUID();
    private final UUID expenseId = UUID.randomUUID();
    private final Schedule schedule = mock(Schedule.class);
    private final Expense expense = mock(Expense.class);
    private final AppUser driver = mock(AppUser.class);
    private final AppUser otherDriver = mock(AppUser.class);
    private final ScheduleRepository schedules = mock(ScheduleRepository.class);
    private final ExpenseRepository expenses = mock(ExpenseRepository.class);
    private final OperationsService service =
        new OperationsService(
            null, schedules, expenses, null, null, null, null, null, null, null, null, null);

    private Fixture() {
      when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
      when(expenses.findById(expenseId)).thenReturn(Optional.of(expense));
      when(driver.getUsername()).thenReturn("driver");
      when(schedule.getDriver()).thenReturn(driver);
      when(schedule.getStatus()).thenReturn(ApprovalStatus.DRAFT);
      when(expense.getRequester()).thenReturn(driver);
      when(expense.getStatus()).thenReturn(ApprovalStatus.DRAFT);
    }

    private void scheduleAsDraft() {
      when(schedule.getDriver()).thenReturn(driver);
    }

    private void expenseAsDraft() {
      when(expense.getRequester()).thenReturn(driver);
    }
  }
}
