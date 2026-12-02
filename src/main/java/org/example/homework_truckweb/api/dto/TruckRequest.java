package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.example.homework_truckweb.domain.TruckStatus;

public record TruckRequest(
    @NotBlank String licensePlate,
    @NotNull @Positive BigDecimal capacity,
    @NotNull TruckStatus status,
    UUID driverId) {}
