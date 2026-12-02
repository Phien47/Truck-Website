package org.example.homework_truckweb.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "inventory_good")
public class Goods {
  @Id @GeneratedValue private UUID id;

  @Column(nullable = false, unique = true, length = 200)
  private String name;

  @Column(name = "good_code", nullable = false, unique = true, length = 100)
  private String goodCode;

  @Column(length = 1000)
  private String description;

  public UUID getId() { return id; }
  public String getName() { return name; }
  public void setName(String value) { name = value; }
  public String getGoodCode() { return goodCode; }
  public void setGoodCode(String value) { goodCode = value; }
  public String getDescription() { return description; }
  public void setDescription(String value) { description = value; }
}
