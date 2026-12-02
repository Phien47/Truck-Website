package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "inventory_transaction_legacy")
public class InventoryTransaction {
  @Id @GeneratedValue private UUID id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private InventoryDirection direction;

  @ManyToOne(optional = false)
  private Goods goods;

  @Column(nullable = false, precision = 14, scale = 2)
  private BigDecimal quantity;

  @ManyToOne
  private Location originLocation;

  @ManyToOne
  private Location destinationLocation;

  @Column(nullable = false)
  private LocalDateTime occurredAt;

  @ManyToOne(optional = false)
  private AppUser responsible;

  @ManyToOne
  private Schedule schedule;

  public UUID getId() {
    return id;
  }

  public InventoryDirection getDirection() {
    return direction;
  }

  public void setDirection(InventoryDirection v) {
    direction = v;
  }

  public Goods getGoods() {
    return goods;
  }

  public void setGoods(Goods v) {
    goods = v;
  }

  public BigDecimal getQuantity() {
    return quantity;
  }

  public void setQuantity(BigDecimal v) {
    quantity = v;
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

  public LocalDateTime getOccurredAt() {
    return occurredAt;
  }

  public void setOccurredAt(LocalDateTime v) {
    occurredAt = v;
  }

  public AppUser getResponsible() {
    return responsible;
  }

  public void setResponsible(AppUser v) {
    responsible = v;
  }

  public Schedule getSchedule() {
    return schedule;
  }

  public void setSchedule(Schedule v) {
    schedule = v;
  }
}
