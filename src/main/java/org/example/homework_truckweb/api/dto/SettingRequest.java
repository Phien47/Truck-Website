package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SettingRequest(
    @NotBlank @Size(max = 100) String key,
    @NotBlank @Size(max = 2000) String value) {}
