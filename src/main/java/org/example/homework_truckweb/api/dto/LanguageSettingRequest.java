package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LanguageSettingRequest(
    @NotBlank
        @Pattern(regexp = "en|vi", message = "{settings.language.invalid}")
        String value) {}
