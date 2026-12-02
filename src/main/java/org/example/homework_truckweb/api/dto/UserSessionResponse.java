package org.example.homework_truckweb.api.dto;

import java.util.Set;
import org.example.homework_truckweb.domain.Permission;
import org.example.homework_truckweb.domain.Role;

public record UserSessionResponse(String username, Role role, Set<Permission> permissions) {}
