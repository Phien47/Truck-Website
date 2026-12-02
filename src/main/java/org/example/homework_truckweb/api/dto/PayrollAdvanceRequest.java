package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record PayrollAdvanceRequest(
    @NotNull @Positive BigDecimal amount,
    String note) {}
