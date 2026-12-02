package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotBlank;

public record ExpenseTypeRequest(@NotBlank String name, boolean active) {}
