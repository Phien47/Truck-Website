package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.example.homework_truckweb.domain.ApprovalStatus;

public record PayrollAdvanceResponse(
    UUID id,
    UUID userId,
    String username,
    String fullName,
    BigDecimal amount,
    LocalDate advanceDate,
    String note,
    ApprovalStatus status,
    LocalDateTime submittedAt,
    LocalDateTime approvedAt) {}
