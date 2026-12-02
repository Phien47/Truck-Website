package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import org.example.homework_truckweb.domain.ApprovalStatus;

public record PayrollAdvanceStatusRequest(@NotNull ApprovalStatus status) {}
