package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

public record ExpenseRequest(
    @NotNull UUID truckId,
    UUID scheduleId,
    @NotNull @Positive BigDecimal amount,
    @NotNull UUID typeId,
    String description) {}
