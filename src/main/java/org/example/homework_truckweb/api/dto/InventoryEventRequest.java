package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.example.homework_truckweb.domain.InventoryTransactionType;

public record InventoryEventRequest(
    @NotNull InventoryTransactionType transactionType,
    UUID originLocationId,
    UUID destinationLocationId) {}
