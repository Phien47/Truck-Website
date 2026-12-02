package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;

public record DriverAvailabilityRequest(@NotNull Boolean online) {}
