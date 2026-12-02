package org.example.homework_truckweb.api.dto;

import org.example.homework_truckweb.domain.Role;

public record TokenResponse(String token, String username, Role role) {}
