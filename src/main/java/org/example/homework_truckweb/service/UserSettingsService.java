package org.example.homework_truckweb.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.example.homework_truckweb.domain.UserSetting;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.repository.UserRepository;
import org.example.homework_truckweb.repository.UserSettingRepository;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserSettingsService {
  private static final String LANGUAGE_KEY = "language";
  private static final String DEFAULT_LANGUAGE = "en";
  private static final Set<String> SUPPORTED_LANGUAGES = Set.of("en", "vi");
  private final UserSettingRepository settings;
  private final UserRepository users;
  private final MessageSource messages;

  public UserSettingsService(
      UserSettingRepository settings, UserRepository users, MessageSource messages) {
    this.settings = settings;
    this.users = users;
    this.messages = messages;
  }

  @Transactional(readOnly = true)
  public Map<String, String> getSettings(UUID userId) {
    Map<String, String> result = new HashMap<>();
    result.put(LANGUAGE_KEY, DEFAULT_LANGUAGE);
    settings.findAllByUser_Id(userId)
        .forEach(setting -> result.put(setting.getSettingKey(), setting.getSettingValue()));
    return result;
  }

  public void update(UUID userId, String key, String value) {
    if (LANGUAGE_KEY.equals(key) && !SUPPORTED_LANGUAGES.contains(value)) {
      throw new AppException(
          ErrorCode.BAD_REQUEST,
          messages.getMessage("settings.language.invalid", null, LocaleContextHolder.getLocale()));
    }

    UserSetting setting =
        settings
            .findByUser_IdAndSettingKey(userId, key)
            .orElseGet(
                () -> {
                  UserSetting created = new UserSetting();
                  created.setUser(users.getReferenceById(userId));
                  created.setSettingKey(key);
                  return created;
                });
    setting.setSettingValue(value);
    settings.save(setting);
  }
}
