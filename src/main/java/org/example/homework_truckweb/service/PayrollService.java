package org.example.homework_truckweb.service;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.*;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.*;
import org.example.homework_truckweb.mapper.PayrollAdvanceMapper;
import org.example.homework_truckweb.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PayrollService {
  private final UserRepository users;
  private final ScheduleRepository schedules;
  private final ExpenseRepository expenses;
  private final PayrollAdvanceRepository advances;
  private final PayrollAdvanceMapper advanceMapper;

  public PayrollService(
      UserRepository users,
      ScheduleRepository schedules,
      ExpenseRepository expenses,
      PayrollAdvanceRepository advances,
      PayrollAdvanceMapper advanceMapper) {
    this.users = users;
    this.schedules = schedules;
    this.expenses = expenses;
    this.advances = advances;
    this.advanceMapper = advanceMapper;
  }

  public PayrollAdvanceResponse addAdvance(PayrollAdvanceRequest request, String username) {
    AppUser user = user(username);
    if (!user.getRole().hasPermission(Permission.PAYROLL_ADVANCE_SUBMIT)) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only employees can submit payroll advances");
    }
    PayrollAdvance advance = advanceMapper.toEntity(request, user);
    LocalDateTime submittedAt = LocalDateTime.now();
    advance.setStatus(ApprovalStatus.PENDING);
    advance.setAdvanceDate(submittedAt.toLocalDate());
    advance.setSubmittedAt(submittedAt);
    return advanceMapper.toResponse(advances.save(advance));
  }

  @Transactional(readOnly = true)
  public List<PayrollAdvanceResponse> myAdvances(
      String username, LocalDate from, LocalDate to) {
    AppUser user = user(username);
    if (!user.getRole().hasPermission(Permission.PAYROLL_ADVANCE_READ_OWN)) {
      throw new AppException(ErrorCode.FORBIDDEN, "You cannot view payroll advances");
    }
    return findAdvances(user.getId(), from, to);
  }

  @Transactional(readOnly = true)
  public List<PayrollAdvanceResponse> advancesForReview(
      UUID userId, LocalDate from, LocalDate to, String username) {
    AppUser actor = user(username);
    if (!actor.getRole().hasPermission(Permission.PAYROLL_ADVANCE_REVIEW)) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only accountants can review payroll advances");
    }
    return findAdvances(userId, from, to);
  }

  public PayrollAdvanceResponse updateAdvanceStatus(
      UUID id, ApprovalStatus status, String username) {
    AppUser actor = user(username);
    if (!actor.getRole().hasPermission(Permission.PAYROLL_ADVANCE_REVIEW)) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only accountants can review payroll advances");
    }
    if (status != ApprovalStatus.APPROVED && status != ApprovalStatus.REJECTED) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Payroll advances can only be approved or rejected");
    }
    PayrollAdvance advance =
        advances
            .findById(id)
            .orElseThrow(
                () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Payroll advance not found: " + id));
    if (advance.getStatus() != ApprovalStatus.PENDING) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only pending payroll advances can be reviewed");
    }
    advance.setStatus(status);
    advance.setApprovedAt(status == ApprovalStatus.APPROVED ? LocalDateTime.now() : null);
    return advanceMapper.toResponse(advance);
  }

  private List<PayrollAdvanceResponse> findAdvances(UUID userId, LocalDate from, LocalDate to) {
    LocalDateTime fromTime = from == null ? null : from.atStartOfDay();
    LocalDateTime toTime = to == null ? null : to.plusDays(1).atStartOfDay();
    return advances.findForReview(userId, fromTime, toTime).stream()
        .map(advanceMapper::toResponse)
        .toList();
  }

  @Transactional(readOnly = true)
  public PayrollReportResponse report(UUID userId, LocalDate from, LocalDate to) {
    AppUser user = user(userId);
    LocalDateTime start = from.atStartOfDay();
    LocalDateTime endExclusive = to.plusDays(1).atStartOfDay();
    BigDecimal scheduleSalary =
        schedules
            .findByDriverIdAndEndAtGreaterThanEqualAndEndAtLessThan(userId, start, endExclusive)
            .stream()
            .filter(s -> s.getStatus() == ApprovalStatus.APPROVED)
            .map(Schedule::getScheduleSalary)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal expenseAmount =
        expenses
            .findByTruck_Driver_IdAndApprovedAtGreaterThanEqualAndApprovedAtLessThanAndStatus(
                userId, start, endExclusive, ApprovalStatus.APPROVED)
            .stream()
            .map(Expense::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal advanceAmount =
        advances.findByUserIdAndAdvanceDateBetween(userId, from, to).stream()
            .filter(advance -> advance.getStatus() == ApprovalStatus.APPROVED)
            .map(PayrollAdvance::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal net =
        user.getBaseSalary().add(scheduleSalary).add(expenseAmount).subtract(advanceAmount);
    return new PayrollReportResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        user.getBaseSalary(),
        scheduleSalary,
        expenseAmount,
        advanceAmount,
        net);
  }

  private AppUser user(UUID id) {
    return users
        .findById(id)
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + id));
  }

  private AppUser user(String username) {
    return users
        .findByUsername(username)
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + username));
  }
}
