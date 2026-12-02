package org.example.homework_truckweb.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PayrollReportResponse(
    UUID userId,
    String username,
    String fullName,
    BigDecimal baseSalary,
    BigDecimal scheduleSalary,
    BigDecimal approvedExpenses,
    BigDecimal advances,
    BigDecimal netPayroll) {}
