package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "inventory_transaction")
public class InventoryEvent {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "transport_order_id", nullable = false)
  private TransportOrder transportOrder;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private InventoryTransactionType transactionType;

  @ManyToOne
  @JoinColumn(name = "origin_location_id")
  private Location originLocation;

  @ManyToOne
  @JoinColumn(name = "destination_location_id")
  private Location destinationLocation;

  @Column(name = "create_at", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  public UUID getId() { return id; }
  public TransportOrder getTransportOrder() { return transportOrder; }
  public void setTransportOrder(TransportOrder value) { transportOrder = value; }
  public InventoryTransactionType getTransactionType() { return transactionType; }
  public void setTransactionType(InventoryTransactionType value) { transactionType = value; }
  public Location getOriginLocation() { return originLocation; }
  public void setOriginLocation(Location value) { originLocation = value; }
  public Location getDestinationLocation() { return destinationLocation; }
  public void setDestinationLocation(Location value) { destinationLocation = value; }
  public LocalDateTime getCreatedAt() { return createdAt; }
}
