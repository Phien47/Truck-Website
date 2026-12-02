package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
public class Expense {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(optional = false)
  private Truck truck;

  @ManyToOne private Schedule schedule;

  @ManyToOne(optional = false)
  private AppUser requester;

  @Column(nullable = false, precision = 14, scale = 2)
  private BigDecimal amount;

  @ManyToOne(optional = false)
  @JoinColumn(name = "type_id", nullable = false)
  private ScheduleExpenseType type;

  @Column(length = 2000)
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ApprovalStatus status = ApprovalStatus.DRAFT;

  private LocalDateTime submittedAt;
  private LocalDateTime approvedAt;

  public UUID getId() {
    return id;
  }

  public Truck getTruck() {
    return truck;
  }

  public void setTruck(Truck v) {
    truck = v;
  }

  public Schedule getSchedule() {
    return schedule;
  }

  public void setSchedule(Schedule v) {
    schedule = v;
  }

  public AppUser getRequester() {
    return requester;
  }

  public void setRequester(AppUser v) {
    requester = v;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal v) {
    amount = v;
  }

  public ScheduleExpenseType getType() {
    return type;
  }

  public void setType(ScheduleExpenseType v) {
    type = v;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String v) {
    description = v;
  }

  public ApprovalStatus getStatus() {
    return status;
  }

  public void setStatus(ApprovalStatus v) {
    status = v;
  }

  public LocalDateTime getSubmittedAt() {
    return submittedAt;
  }

  public void setSubmittedAt(LocalDateTime v) {
    submittedAt = v;
  }

  public LocalDateTime getApprovedAt() {
    return approvedAt;
  }

  public void setApprovedAt(LocalDateTime v) {
    approvedAt = v;
  }
}
