package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record WarehouseInventoryBalanceResponse(
    UUID goodsId,
    String goodsName,
    UUID locationId,
    String locationName,
    BigDecimal quantity) {}
