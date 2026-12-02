package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "transport_order")
public class TransportOrder {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(optional = false)
  private Goods goods;

  @Column(nullable = false, precision = 14, scale = 2)
  private BigDecimal quantity;

  @ManyToOne(optional = false)
  private Location originLocation;

  @ManyToOne(optional = false)
  private Location destinationLocation;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private TransportDirection direction;

  public UUID getId() { return id; }
  public Goods getGoods() { return goods; }
  public void setGoods(Goods value) { goods = value; }
  public BigDecimal getQuantity() { return quantity; }
  public void setQuantity(BigDecimal value) { quantity = value; }
  public Location getOriginLocation() { return originLocation; }
  public void setOriginLocation(Location value) { originLocation = value; }
  public Location getDestinationLocation() { return destinationLocation; }
  public void setDestinationLocation(Location value) { destinationLocation = value; }
  public TransportDirection getDirection() { return direction; }
  public void setDirection(TransportDirection value) { direction = value; }
}
