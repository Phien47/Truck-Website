package org.example.homework_truckweb.api.dto;

import java.util.UUID;

public record ExpenseTypeResponse(UUID id, String name, boolean active) {}
