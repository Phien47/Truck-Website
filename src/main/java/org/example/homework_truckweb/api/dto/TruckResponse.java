package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.util.UUID;
import org.example.homework_truckweb.domain.TruckStatus;

public record TruckResponse(
    UUID id,
    String licensePlate,
    BigDecimal capacity,
    TruckStatus status,
    UUID driverId,
    String driverName) {}
