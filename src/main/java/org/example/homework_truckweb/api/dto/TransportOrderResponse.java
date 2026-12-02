package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.util.UUID;
import org.example.homework_truckweb.domain.ScheduleGoodsStatus;
import org.example.homework_truckweb.domain.TransportDirection;

public record TransportOrderResponse(
    UUID id,
    UUID goodsId,
    String goodsName,
    BigDecimal quantity,
    UUID originLocationId,
    String originLocationName,
    String originProvince,
    UUID destinationLocationId,
    String destinationLocationName,
    String destinationProvince,
    TransportDirection direction,
    UUID scheduleGoodsId,
    UUID scheduleId,
    ScheduleGoodsStatus scheduleStatus) {}
