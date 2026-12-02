package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.UserSetting;
import org.example.homework_truckweb.repository.UserRepository;
import org.example.homework_truckweb.repository.UserSettingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;

class UserSettingsServiceTest {
  private final UserSettingRepository settings = mock(UserSettingRepository.class);
  private final UserRepository users = mock(UserRepository.class);
  private final UserSettingsService service =
      new UserSettingsService(settings, users, mock(MessageSource.class));

  @Test
  void settingsAreScopedToUserAndDefaultLanguageIsEnglish() {
    UUID userId = UUID.randomUUID();
    UserSetting languageSetting = new UserSetting();
    languageSetting.setSettingKey("language");
    languageSetting.setSettingValue("vi");
    UserSetting themeSetting = new UserSetting();
    themeSetting.setSettingKey("theme");
    themeSetting.setSettingValue("dark");
    when(settings.findAllByUser_Id(userId)).thenReturn(List.of(languageSetting, themeSetting));

    assertEquals(
        Map.of("language", "vi", "theme", "dark"),
        service.getSettings(userId));

    UUID userWithoutSettings = UUID.randomUUID();
    when(settings.findAllByUser_Id(userWithoutSettings)).thenReturn(List.of());
    assertEquals(Map.of("language", "en"), service.getSettings(userWithoutSettings));
  }

  @Test
  void updateCreatesTheSettingForTheAuthenticatedUser() {
    UUID userId = UUID.randomUUID();
    AppUser user = mock(AppUser.class);
    when(settings.findByUser_IdAndSettingKey(userId, "language")).thenReturn(Optional.empty());
    when(settings.findByUser_IdAndSettingKey(userId, "theme")).thenReturn(Optional.empty());
    when(users.getReferenceById(userId)).thenReturn(user);

    service.update(userId, "language", "vi");
    service.update(userId, "theme", "dark");

    verify(settings)
        .save(
            org.mockito.ArgumentMatchers.argThat(
                setting ->
                    setting.getUser() == user
                        && setting.getSettingKey().equals("language")
                        && setting.getSettingValue().equals("vi")));
    verify(settings).findByUser_IdAndSettingKey(userId, "language");
    verify(settings)
        .save(
            org.mockito.ArgumentMatchers.argThat(
                setting ->
                    setting.getUser() == user
                        && setting.getSettingKey().equals("theme")
                        && setting.getSettingValue().equals("dark")));
  }
}
