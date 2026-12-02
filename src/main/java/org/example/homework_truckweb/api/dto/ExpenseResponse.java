package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.util.UUID;
import org.example.homework_truckweb.domain.ApprovalStatus;

public record ExpenseResponse(
    UUID id,
    UUID truckId,
    UUID scheduleId,
    UUID requesterId,
    BigDecimal amount,
    UUID typeId,
    String type,
    String description,
    ApprovalStatus status) {}
