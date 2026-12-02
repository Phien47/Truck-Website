package org.example.homework_truckweb.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.UserSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserSettingRepository extends JpaRepository<UserSetting, UUID> {
  List<UserSetting> findAllByUser_Id(UUID userId);

  Optional<UserSetting> findByUser_IdAndSettingKey(UUID userId, String settingKey);
}
