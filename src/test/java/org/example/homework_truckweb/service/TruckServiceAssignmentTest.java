package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.mapper.TruckMapper;
import org.example.homework_truckweb.repository.TruckRepository;
import org.example.homework_truckweb.repository.UserRepository;
import org.junit.jupiter.api.Test;

class TruckServiceAssignmentTest {
  @Test
  void assigningDriverClearsTheirPreviousTruck() {
    UUID driverId = UUID.randomUUID();
    UUID truckId = UUID.randomUUID();
    AppUser manager = mock(AppUser.class);
    AppUser driver = mock(AppUser.class);
    Truck previousTruck = mock(Truck.class);
    Truck targetTruck = mock(Truck.class);
    TruckRepository trucks = mock(TruckRepository.class);
    UserRepository users = mock(UserRepository.class);

    when(manager.getRole()).thenReturn(Role.MANAGER);
    when(driver.getId()).thenReturn(driverId);
    when(driver.getRole()).thenReturn(Role.DRIVER);
    when(users.findByUsername("manager")).thenReturn(Optional.of(manager));
    when(users.findById(driverId)).thenReturn(Optional.of(driver));
    when(trucks.findById(truckId)).thenReturn(Optional.of(targetTruck));
    when(trucks.findByDriverId(driverId)).thenReturn(List.of(previousTruck));
    when(targetTruck.getDriver()).thenReturn(null, driver);
    when(targetTruck.getStatus()).thenReturn(TruckStatus.AVAILABLE);
    when(targetTruck.getId()).thenReturn(truckId);
    when(targetTruck.getLicensePlate()).thenReturn("TRUCK-1");
    when(targetTruck.getCapacity()).thenReturn(BigDecimal.ONE);
    when(previousTruck.getStatus()).thenReturn(TruckStatus.AVAILABLE);
    when(trucks.save(targetTruck)).thenReturn(targetTruck);

    TruckService service = new TruckService(trucks, users, null, new TruckMapper());

    var response = service.assignDriver(truckId, driverId, "manager");

    assertEquals(driverId, response.driverId());
    verify(previousTruck).setDriver(null);
    verify(targetTruck).setDriver(driver);
  }
}
