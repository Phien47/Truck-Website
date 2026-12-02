package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DriverRegistrationRequest(
    @NotBlank String username,
    @NotBlank @Size(min = 8) String password,
    @NotBlank @Size(max = 200) String fullName,
    @NotBlank @Email @Size(max = 320) String email,
    @NotBlank @Pattern(regexp = "\\d{6}") String otp) {}
