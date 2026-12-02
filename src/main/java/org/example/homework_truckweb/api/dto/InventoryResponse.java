package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.example.homework_truckweb.domain.InventoryDirection;

public record InventoryResponse(
    UUID id,
    InventoryDirection direction,
    UUID goodsId,
    String goodsType,
    BigDecimal quantity,
    UUID originLocationId,
    String originLocationName,
    String originProvince,
    UUID destinationLocationId,
    String destinationLocationName,
    String destinationProvince,
    LocalDateTime occurredAt,
    UUID responsibleId,
    UUID scheduleId,
    String routeName) {}
