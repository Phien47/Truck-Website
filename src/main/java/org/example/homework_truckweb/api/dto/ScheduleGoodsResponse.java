package org.example.homework_truckweb.api.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import org.example.homework_truckweb.domain.ScheduleGoodsStatus;

public record ScheduleGoodsResponse(
    UUID id,
    UUID scheduleId,
    UUID transportOrderId,
    LocalDateTime createAt,
    ScheduleGoodsStatus status) {}
