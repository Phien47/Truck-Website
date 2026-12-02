package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.example.homework_truckweb.domain.InventoryDirection;

public record InventoryRequest(
    @NotNull InventoryDirection direction,
    @NotNull UUID goodsId,
    @NotNull @Positive BigDecimal quantity,
    UUID scheduleId) {
  public InventoryRequest(
      InventoryDirection direction, UUID goodsId, BigDecimal quantity) {
    this(direction, goodsId, quantity, null);
  }
}
