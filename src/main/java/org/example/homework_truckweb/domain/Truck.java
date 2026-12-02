package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

@Entity
public class Truck implements Persistable<UUID> {
  @Id private UUID id;

  @Transient private boolean newEntity = true;

  public void setId(UUID id) {
    this.id = id;
  }

  @Override
  public boolean isNew() {
    return newEntity;
  }

  @PrePersist
  private void prepareForInsert() {
    if (id == null) {
      id = UUID.randomUUID();
    }
    newEntity = false;
  }

  @PostLoad
  @PostPersist
  private void markNotNew() {
    newEntity = false;
  }

  @Column(nullable = false, unique = true)
  private String licensePlate;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal capacity;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TruckStatus status = TruckStatus.AVAILABLE;

  @ManyToOne private AppUser driver;

  @Override
  public UUID getId() {
    return id;
  }

  public String getLicensePlate() {
    return licensePlate;
  }

  public void setLicensePlate(String v) {
    licensePlate = v;
  }

  public BigDecimal getCapacity() {
    return capacity;
  }

  public void setCapacity(BigDecimal v) {
    capacity = v;
  }

  public TruckStatus getStatus() {
    return status;
  }

  public void setStatus(TruckStatus v) {
    status = v;
  }

  public AppUser getDriver() {
    return driver;
  }

  public void setDriver(AppUser v) {
    driver = v;
  }
}
