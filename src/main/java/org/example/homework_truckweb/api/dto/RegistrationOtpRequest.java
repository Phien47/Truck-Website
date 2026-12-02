package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegistrationOtpRequest(@NotBlank @Email String email) {}
