package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.homework_truckweb.domain.Role;

public record RegisterRequest(
    @NotBlank String username,
    @NotBlank @Size(min = 8) String password,
    @NotBlank String fullName,
    @Email String email,
    @NotNull Role role) {}
