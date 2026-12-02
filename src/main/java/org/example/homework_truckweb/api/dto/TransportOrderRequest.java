package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;
import org.example.homework_truckweb.domain.TransportDirection;

public record TransportOrderRequest(
    @NotNull UUID goodsId,
    @NotNull @Positive BigDecimal quantity,
    @NotNull UUID originLocationId,
    @NotNull UUID destinationLocationId,
    @NotNull TransportDirection direction) {}
