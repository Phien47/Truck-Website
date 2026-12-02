package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record UserSalaryResponse(UUID userId, BigDecimal baseSalary) {}
