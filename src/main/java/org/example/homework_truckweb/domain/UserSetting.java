package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(
    name = "user_setting",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_user_setting_user_key",
            columnNames = {"user_id", "setting_key"}))
public class UserSetting {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private AppUser user;

  @Column(name = "setting_key", nullable = false, length = 100)
  private String settingKey;

  @Column(name = "setting_value", nullable = false, length = 2000)
  private String settingValue;

  public UUID getId() {
    return id;
  }

  public AppUser getUser() {
    return user;
  }

  public void setUser(AppUser user) {
    this.user = user;
  }

  public String getSettingKey() {
    return settingKey;
  }

  public void setSettingKey(String settingKey) {
    this.settingKey = settingKey;
  }

  public String getSettingValue() {
    return settingValue;
  }

  public void setSettingValue(String settingValue) {
    this.settingValue = settingValue;
  }
}
