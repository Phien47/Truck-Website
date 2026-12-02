package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
public class RouteTemplate {
  @Id @GeneratedValue private UUID id;

  @Column(nullable = false)
  private String name;

  @ManyToOne(optional = false)
  private Location originLocation;

  @ManyToOne(optional = false)
  private Location destinationLocation;

  private boolean active = true;

  public UUID getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public void setName(String v) {
    name = v;
  }

  public Location getOriginLocation() {
    return originLocation;
  }

  public void setOriginLocation(Location v) {
    originLocation = v;
  }

  public Location getDestinationLocation() {
    return destinationLocation;
  }

  public void setDestinationLocation(Location v) {
    destinationLocation = v;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean v) {
    active = v;
  }
}
