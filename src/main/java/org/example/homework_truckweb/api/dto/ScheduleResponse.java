package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.example.homework_truckweb.domain.ApprovalStatus;

public record ScheduleResponse(
    UUID id,
    UUID routeId,
    String routeName,
    UUID truckId,
    UUID driverId,
    LocalDateTime scheduledAt,
    LocalDateTime startAt,
    LocalDateTime endAt,
    BigDecimal scheduleSalary,
    String documentUrls,
    ApprovalStatus status) {
  public ScheduleResponse(
      UUID id,
      UUID routeId,
      String routeName,
      UUID truckId,
      UUID driverId,
      LocalDateTime scheduledAt,
      BigDecimal scheduleSalary,
      String documentUrls,
      ApprovalStatus status) {
    this(
        id,
        routeId,
        routeName,
        truckId,
        driverId,
        scheduledAt,
        null,
        null,
        scheduleSalary,
        documentUrls,
        status);
  }
}
