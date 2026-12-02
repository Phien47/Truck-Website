package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "schedule_goods", uniqueConstraints = {
    @UniqueConstraint(name = "uq_schedule_goods_order", columnNames = {"transport_order_id"})
})
public class ScheduleGoods {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "schedule_id", nullable = false)
  private Schedule schedule;

  @ManyToOne(optional = false)
  @JoinColumn(name = "transport_order_id", nullable = false)
  private TransportOrder transportOrder;

  @Column(name = "create_at", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private ScheduleGoodsStatus status = ScheduleGoodsStatus.ON_SHIPPING;

  public UUID getId() { return id; }
  public Schedule getSchedule() { return schedule; }
  public void setSchedule(Schedule value) { schedule = value; }
  public TransportOrder getTransportOrder() { return transportOrder; }
  public void setTransportOrder(TransportOrder value) { transportOrder = value; }
  public LocalDateTime getCreatedAt() { return createdAt; }
  public ScheduleGoodsStatus getStatus() { return status; }
  public void setStatus(ScheduleGoodsStatus value) { status = value; }
}
