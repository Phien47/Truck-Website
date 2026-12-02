package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.Role;
import org.example.homework_truckweb.domain.Truck;
import org.example.homework_truckweb.domain.TruckStatus;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.mapper.TruckMapper;
import org.example.homework_truckweb.repository.TruckRepository;
import org.example.homework_truckweb.repository.UserRepository;
import org.junit.jupiter.api.Test;

class TruckServiceMaintenanceTest {
  @Test
  void completingMaintenanceMakesTruckAvailable() {
    UUID truckId = UUID.randomUUID();
    AppUser admin = mock(AppUser.class);
    Truck truck = mock(Truck.class);
    TruckRepository trucks = mock(TruckRepository.class);
    UserRepository users = mock(UserRepository.class);

    when(admin.getRole()).thenReturn(Role.ADMIN);
    when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
    when(trucks.findById(truckId)).thenReturn(Optional.of(truck));
    when(trucks.save(truck)).thenReturn(truck);
    when(truck.getStatus()).thenReturn(TruckStatus.UNDER_MAINTENANCE, TruckStatus.AVAILABLE);
    when(truck.getLicensePlate()).thenReturn("TRUCK-1");
    when(truck.getCapacity()).thenReturn(BigDecimal.ONE);

    TruckService service = new TruckService(trucks, users, null, new TruckMapper());

    var response = service.completeMaintain(truckId, "admin");

    assertEquals(TruckStatus.AVAILABLE, response.status());
    verify(truck).setStatus(TruckStatus.AVAILABLE);
    verify(trucks).save(truck);
  }

  @Test
  void completingMaintenanceRejectsTruckNotUnderMaintenance() {
    UUID truckId = UUID.randomUUID();
    AppUser admin = mock(AppUser.class);
    Truck truck = mock(Truck.class);
    TruckRepository trucks = mock(TruckRepository.class);
    UserRepository users = mock(UserRepository.class);

    when(admin.getRole()).thenReturn(Role.ADMIN);
    when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
    when(trucks.findById(truckId)).thenReturn(Optional.of(truck));
    when(truck.getStatus()).thenReturn(TruckStatus.AVAILABLE);

    TruckService service = new TruckService(trucks, users, null, new TruckMapper());

    AppException exception =
        assertThrows(AppException.class, () -> service.completeMaintain(truckId, "admin"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(trucks, never()).save(any());
  }
}
