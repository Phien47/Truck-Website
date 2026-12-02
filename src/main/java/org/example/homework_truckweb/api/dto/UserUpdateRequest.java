package org.example.homework_truckweb.api.dto;

import org.example.homework_truckweb.domain.Role;

public record UserUpdateRequest(Role role, Boolean enabled, String fullName) {}
