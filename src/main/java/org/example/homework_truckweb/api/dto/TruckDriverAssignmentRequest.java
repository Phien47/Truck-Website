package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record TruckDriverAssignmentRequest(@NotNull UUID driverId) {}
