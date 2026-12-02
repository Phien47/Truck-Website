package org.example.homework_truckweb.api;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAuthority('REPORT_READ')")
public class ReportController {
  final TruckRepository trucks;
  final ExpenseRepository expenses;
  final ScheduleRepository schedules;
  final QueryDslReadRepository readRepository;

  public ReportController(
      TruckRepository t,
      ExpenseRepository e,
      ScheduleRepository s,
      QueryDslReadRepository readRepository) {
    trucks = t;
    expenses = e;
    schedules = s;
    this.readRepository = readRepository;
  }

  record ExpenseLine(UUID id, BigDecimal amount, String type, ApprovalStatus status) {}

  record ScheduleLine(
      UUID id,
      String route,
      String truck,
      String driver,
      LocalDateTime scheduledAt,
      BigDecimal scheduleSalary,
      ApprovalStatus status,
      String documents) {}

  record TruckExpense(
      UUID truckId, String licensePlate, BigDecimal total, Page<ExpenseLine> expenses) {}

  record Summary(BigDecimal totalExpenses, long trips) {}

  @GetMapping("/truck-expenses/{truckId}")
  TruckExpense oneTruck(@PathVariable UUID truckId, Pageable pageable) {
    Truck t =
        trucks
            .findById(truckId)
            .orElseThrow(
                () ->
                    new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Truck not found: " + truckId));
    return new TruckExpense(
        t.getId(),
        t.getLicensePlate(),
        readRepository.totalExpensesByTruck(truckId),
        readRepository.expensesByTruck(truckId, pageable).map(this::expense));
  }

  @GetMapping("/transportation-expenses")
  Summary allExpenses() {
    return new Summary(
        expenses.findAll().stream()
            .map(Expense::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add),
        schedules.count());
  }

  @GetMapping("/schedules/{truckId}")
  Page<ScheduleLine> truckSchedules(
      @PathVariable UUID truckId,
      @RequestParam(required = false) LocalDateTime from,
      @RequestParam(required = false) LocalDateTime to,
      Pageable pageable) {
    if (from == null) from = LocalDateTime.of(2000, 1, 1, 0, 0);
    if (to == null) to = LocalDateTime.of(2100, 1, 1, 0, 0);
    return readRepository
        .schedulesForTruck(truckId, from, to, pageable)
        .map(this::schedule);
  }

  @GetMapping("/schedules")
  Page<ScheduleLine> allSchedules(
      @RequestParam(required = false) LocalDateTime from,
      @RequestParam(required = false) LocalDateTime to,
      Pageable pageable) {
    if (from == null) from = LocalDateTime.of(2000, 1, 1, 0, 0);
    if (to == null) to = LocalDateTime.of(2100, 1, 1, 0, 0);
    return readRepository.schedulesBetween(from, to, pageable).map(this::schedule);
  }

  private ExpenseLine expense(Expense e) {
    return new ExpenseLine(e.getId(), e.getAmount(), e.getType().getName(), e.getStatus());
  }

  private ScheduleLine schedule(Schedule x) {
    return new ScheduleLine(
        x.getId(),
        x.getRoute().getName(),
        x.getTruck().getLicensePlate(),
        x.getDriver().getFullName(),
        x.getScheduledAt(),
        x.getScheduleSalary(),
        x.getStatus(),
        x.getDocumentUrls());
  }
}
