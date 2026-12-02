package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record UserSalaryUpdateRequest(@NotNull @PositiveOrZero BigDecimal baseSalary) {}
