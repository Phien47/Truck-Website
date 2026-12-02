package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ScheduleRequest(
    UUID routeId,
    @NotNull UUID truckId,
    UUID driverId,
    LocalDateTime scheduledAt,
    @PositiveOrZero
    BigDecimal scheduleSalary,
    String documentUrls) {}
