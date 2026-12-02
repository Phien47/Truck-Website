package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.mockito.ArgumentCaptor;
import org.example.homework_truckweb.api.dto.PayrollAdvanceRequest;
import org.example.homework_truckweb.api.dto.PayrollAdvanceResponse;
import org.example.homework_truckweb.api.dto.PayrollReportResponse;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.ApprovalStatus;
import org.example.homework_truckweb.domain.PayrollAdvance;
import org.example.homework_truckweb.domain.Role;
import org.example.homework_truckweb.mapper.PayrollAdvanceMapper;
import org.example.homework_truckweb.repository.ExpenseRepository;
import org.example.homework_truckweb.repository.PayrollAdvanceRepository;
import org.example.homework_truckweb.repository.ScheduleRepository;
import org.example.homework_truckweb.repository.UserRepository;
import org.junit.jupiter.api.Test;

class PayrollServiceAdvanceTest {
  @Test
  void driverSubmissionCreatesPendingAdvanceWithSubmittedTimestamp() {
    AppUser driver = mock(AppUser.class);
    PayrollAdvance advance = mock(PayrollAdvance.class);
    PayrollAdvanceResponse response = mock(PayrollAdvanceResponse.class);
    PayrollAdvanceRequest request =
        new PayrollAdvanceRequest(BigDecimal.TEN, "Fuel advance");
    UserRepository users = mock(UserRepository.class);
    PayrollAdvanceRepository advances = mock(PayrollAdvanceRepository.class);
    PayrollAdvanceMapper mapper = mock(PayrollAdvanceMapper.class);

    when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
    when(driver.getRole()).thenReturn(Role.DRIVER);
    when(mapper.toEntity(request, driver)).thenReturn(advance);
    when(advances.save(advance)).thenReturn(advance);
    when(mapper.toResponse(advance)).thenReturn(response);
    PayrollService service =
        new PayrollService(users, null, null, advances, mapper);

    assertEquals(response, service.addAdvance(request, "driver"));

    verify(advance).setStatus(ApprovalStatus.PENDING);
    ArgumentCaptor<LocalDate> advanceDate = ArgumentCaptor.forClass(LocalDate.class);
    ArgumentCaptor<LocalDateTime> submittedAt = ArgumentCaptor.forClass(LocalDateTime.class);
    verify(advance).setAdvanceDate(advanceDate.capture());
    verify(advance).setSubmittedAt(submittedAt.capture());
    assertEquals(submittedAt.getValue().toLocalDate(), advanceDate.getValue());
  }

  @Test
  void accountantApprovalSetsApprovedTimestamp() {
    AppUser accountant = mock(AppUser.class);
    PayrollAdvance advance = mock(PayrollAdvance.class);
    PayrollAdvanceResponse response = mock(PayrollAdvanceResponse.class);
    UserRepository users = mock(UserRepository.class);
    PayrollAdvanceRepository advances = mock(PayrollAdvanceRepository.class);
    PayrollAdvanceMapper mapper = mock(PayrollAdvanceMapper.class);

    when(users.findByUsername("accountant")).thenReturn(Optional.of(accountant));
    when(accountant.getRole()).thenReturn(Role.ACCOUNTANT);
    when(advances.findById(any())).thenReturn(Optional.of(advance));
    when(advance.getStatus()).thenReturn(ApprovalStatus.PENDING);
    when(mapper.toResponse(advance)).thenReturn(response);
    PayrollService service =
        new PayrollService(users, null, null, advances, mapper);

    assertEquals(
        response,
        service.updateAdvanceStatus(
            UUID.randomUUID(), ApprovalStatus.APPROVED, "accountant"));

    verify(advance).setStatus(ApprovalStatus.APPROVED);
    verify(advance).setApprovedAt(any(LocalDateTime.class));
  }

  @Test
  void payrollReportSubtractsOnlyApprovedAdvances() {
    UUID userId = UUID.randomUUID();
    AppUser user = mock(AppUser.class);
    PayrollAdvance approved = new PayrollAdvance();
    approved.setAmount(new BigDecimal("40.00"));
    approved.setStatus(ApprovalStatus.APPROVED);
    PayrollAdvance pending = new PayrollAdvance();
    pending.setAmount(new BigDecimal("75.00"));
    pending.setStatus(ApprovalStatus.PENDING);
    UserRepository users = mock(UserRepository.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    ExpenseRepository expenses = mock(ExpenseRepository.class);
    PayrollAdvanceRepository advances = mock(PayrollAdvanceRepository.class);

    when(users.findById(userId)).thenReturn(Optional.of(user));
    when(user.getBaseSalary()).thenReturn(new BigDecimal("1000.00"));
    when(user.getUsername()).thenReturn("driver");
    when(user.getFullName()).thenReturn("Driver");
    when(schedules.findByDriverIdAndEndAtGreaterThanEqualAndEndAtLessThan(
            eq(userId), any(LocalDateTime.class), any(LocalDateTime.class)))
        .thenReturn(List.of());
    when(expenses.findByTruck_Driver_IdAndApprovedAtGreaterThanEqualAndApprovedAtLessThanAndStatus(
            eq(userId),
            any(LocalDateTime.class),
            any(LocalDateTime.class),
            eq(ApprovalStatus.APPROVED)))
        .thenReturn(List.of());
    when(advances.findByUserIdAndAdvanceDateBetween(
            userId, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)))
        .thenReturn(List.of(approved, pending));

    PayrollService service =
        new PayrollService(users, schedules, expenses, advances, mock(PayrollAdvanceMapper.class));

    PayrollReportResponse report =
        service.report(userId, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));

    assertEquals(new BigDecimal("40.00"), report.advances());
    assertEquals(new BigDecimal("960.00"), report.netPayroll());
  }
}
