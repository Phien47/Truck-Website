package org.example.homework_truckweb.mapper;

import org.example.homework_truckweb.api.dto.RegisterRequest;
import org.example.homework_truckweb.api.dto.UserResponse;
import org.example.homework_truckweb.api.dto.UserUpdateRequest;
import org.example.homework_truckweb.domain.AppUser;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
  public AppUser toEntity(RegisterRequest request, String encodedPassword) {
    AppUser user = new AppUser();
    user.setUsername(request.username());
    user.setPassword(encodedPassword);
    user.setFullName(request.fullName());
    user.setEmail(normalizeEmail(request.email()));
    user.setRole(request.role());
    return user;
  }

  public void updateEntity(UserUpdateRequest request, AppUser user) {
    if (request.role() != null) user.setRole(request.role());
    if (request.enabled() != null) user.setEnabled(request.enabled());
    if (request.fullName() != null && !request.fullName().isBlank()) {
      user.setFullName(request.fullName());
    }
  }

  public UserResponse toResponse(AppUser user) {
    return new UserResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        user.getEmail(),
        user.getRole(),
        user.isEnabled(),
        user.isOnline());
  }

  private String normalizeEmail(String email) {
    if (email == null || email.isBlank()) return null;
    return email.trim().toLowerCase(java.util.Locale.ROOT);
  }
}
