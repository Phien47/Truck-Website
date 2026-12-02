package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "locations")
public class Location {
  @Id @GeneratedValue private UUID id;

  @Column(nullable = false, length = 150)
  private String locationName;

  @Column(nullable = false, length = 100)
  private String province;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private LocationStatus status = LocationStatus.ACTIVE;

  @Column(nullable = false, length = 500)
  private String address;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private LocationType locationType;

  public UUID getId() { return id; }
  public String getLocationName() { return locationName; }
  public void setLocationName(String value) { locationName = value; }
  public String getProvince() { return province; }
  public void setProvince(String value) { province = value; }
  public LocationStatus getStatus() { return status; }
  public void setStatus(LocationStatus value) { status = value; }
  public String getAddress() { return address; }
  public void setAddress(String value) { address = value; }
  public LocationType getLocationType() { return locationType; }
  public void setLocationType(LocationType value) { locationType = value; }
}
