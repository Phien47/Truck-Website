package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;

public record InventoryBalanceResponse(String goodsType, BigDecimal quantity) {}
