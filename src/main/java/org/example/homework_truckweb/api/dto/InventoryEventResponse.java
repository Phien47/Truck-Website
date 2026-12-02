package org.example.homework_truckweb.api.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import org.example.homework_truckweb.domain.InventoryTransactionType;

public record InventoryEventResponse(
    UUID id,
    UUID transportOrderId,
    String goodsName,
    InventoryTransactionType transactionType,
    UUID originLocationId,
    String originLocationName,
    UUID destinationLocationId,
    String destinationLocationName,
    LocalDateTime createAt) {}
