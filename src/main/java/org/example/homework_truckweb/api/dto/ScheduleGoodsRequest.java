package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ScheduleGoodsRequest(
    @NotNull UUID scheduleId,
    @NotNull UUID transportOrderId) {}
