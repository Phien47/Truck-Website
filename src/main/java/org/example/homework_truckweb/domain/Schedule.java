package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "transport_schedules")
public class Schedule {
  @Id @GeneratedValue private UUID id;

  @ManyToOne
  @JoinColumn(nullable = true)
  private RouteTemplate route;

  @ManyToOne(optional = false)
  private Truck truck;

  @ManyToOne(optional = false)
  private AppUser driver;

  @Column(nullable = false)
  private LocalDateTime scheduledAt;

  private LocalDateTime startAt;
  private LocalDateTime endAt;

  @Column(nullable = false, precision = 14, scale = 2)
  private BigDecimal scheduleSalary = BigDecimal.ZERO;

  @Column(length = 2000)
  private String documentUrls;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ApprovalStatus status = ApprovalStatus.DRAFT;

  private LocalDateTime submittedAt;
  private LocalDateTime approvedAt;

  public UUID getId() {
    return id;
  }

  public RouteTemplate getRoute() {
    return route;
  }

  public void setRoute(RouteTemplate v) {
    route = v;
  }

  public Truck getTruck() {
    return truck;
  }

  public void setTruck(Truck v) {
    truck = v;
  }

  public AppUser getDriver() {
    return driver;
  }

  public void setDriver(AppUser v) {
    driver = v;
  }

  public LocalDateTime getScheduledAt() {
    return scheduledAt;
  }

  public void setScheduledAt(LocalDateTime v) {
    scheduledAt = v;
  }

  public LocalDateTime getStartAt() {
    return startAt;
  }

  public void setStartAt(LocalDateTime v) {
    startAt = v;
  }

  public LocalDateTime getEndAt() {
    return endAt;
  }

  public void setEndAt(LocalDateTime v) {
    endAt = v;
  }

  public BigDecimal getScheduleSalary() {
    return scheduleSalary;
  }

  public void setScheduleSalary(BigDecimal scheduleSalary) {
    this.scheduleSalary = scheduleSalary;
  }

  public String getDocumentUrls() {
    return documentUrls;
  }

  public void setDocumentUrls(String v) {
    documentUrls = v;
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
