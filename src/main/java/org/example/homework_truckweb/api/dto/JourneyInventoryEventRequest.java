package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import org.example.homework_truckweb.domain.InventoryTransactionType;

public record JourneyInventoryEventRequest(@NotNull InventoryTransactionType transactionType) {}
