package org.example.homework_truckweb.api.dto;

import java.util.UUID;
import org.example.homework_truckweb.domain.Role;

public record UserResponse(
    UUID id, String username, String fullName, String email, Role role, boolean enabled, boolean online) {}
