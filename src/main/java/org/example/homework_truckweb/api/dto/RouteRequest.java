package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record RouteRequest(
    @NotNull UUID originLocationId,
    @NotNull UUID destinationLocationId,
    boolean active) {}
