package org.example.homework_truckweb.api;

import jakarta.validation.Valid;
import java.util.Map;
import org.example.homework_truckweb.api.dto.LanguageSettingRequest;
import org.example.homework_truckweb.api.dto.SettingRequest;
import org.example.homework_truckweb.security.AuthenticatedUser;
import org.example.homework_truckweb.service.UserSettingsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings")
public class UserSettingsController {
  private final UserSettingsService settings;

  public UserSettingsController(UserSettingsService settings) {
    this.settings = settings;
  }

  @GetMapping
  Map<String, String> getSettings(@AuthenticationPrincipal AuthenticatedUser user) {
    return settings.getSettings(user.userId());
  }

  @PutMapping("/language")
  void updateLanguage(
      @AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody LanguageSettingRequest request) {
    settings.update(user.userId(), "language", request.value());
  }

  @PutMapping
  void updateSetting(
      @AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody SettingRequest request) {
    settings.update(user.userId(), request.key(), request.value());
  }
}
