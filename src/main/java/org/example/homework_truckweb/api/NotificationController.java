package org.example.homework_truckweb.api;

import org.example.homework_truckweb.api.dto.PendingApprovalResponse;
import org.example.homework_truckweb.domain.ApprovalStatus;
import org.example.homework_truckweb.repository.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("hasAuthority('NOTIFICATION_READ')")
public class NotificationController {
  private final ScheduleRepository schedules;
  private final ExpenseRepository expenses;

  public NotificationController(ScheduleRepository schedules, ExpenseRepository expenses) {
    this.schedules = schedules;
    this.expenses = expenses;
  }

  @GetMapping("/pending-approvals")
  public PendingApprovalResponse pendingApprovals() {
    return new PendingApprovalResponse(
        schedules.countByStatus(ApprovalStatus.PENDING),
        expenses.countByStatus(ApprovalStatus.PENDING));
  }
}
