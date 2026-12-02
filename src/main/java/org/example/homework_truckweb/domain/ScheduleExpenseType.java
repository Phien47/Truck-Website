package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "schedule_expense_type")
public class ScheduleExpenseType {
  @Id @GeneratedValue private UUID id;

  @Column(nullable = false, unique = true)
  private String name;

  @Column(nullable = false)
  private boolean active = true;

  public UUID getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}
