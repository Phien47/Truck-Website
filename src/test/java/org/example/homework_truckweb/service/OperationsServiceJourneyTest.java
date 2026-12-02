package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.mapper.ScheduleMapper;
import org.example.homework_truckweb.repository.ScheduleRepository;
import org.example.homework_truckweb.repository.ScheduleGoodsRepository;
import org.example.homework_truckweb.repository.UserRepository;
import org.junit.jupiter.api.Test;

class OperationsServiceJourneyTest {
  @Test
  void cannotStartJourneyWhileAnotherJourneyIsRunning() {
    UUID driverId = UUID.randomUUID();
    UUID scheduleId = UUID.randomUUID();
    AppUser driver = mock(AppUser.class);
    Schedule schedule = mock(Schedule.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    UserRepository users = mock(UserRepository.class);

    when(driver.getId()).thenReturn(driverId);
    when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(schedule.getDriver()).thenReturn(driver);
    when(schedule.getStatus()).thenReturn(ApprovalStatus.APPROVED);
    when(schedules.existsByDriverIdAndStartAtIsNotNullAndEndAtIsNull(driverId))
        .thenReturn(true);

    OperationsService service =
        new OperationsService(
            null, schedules, null, null, null, users, null, null, null, new ScheduleMapper(),
            null, null);

    AppException exception =
        assertThrows(AppException.class, () -> service.startJourney(scheduleId, "driver"));

    org.junit.jupiter.api.Assertions.assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(schedule, never()).setStartAt(any());
  }

  @Test
  void startingAndEndingJourneyUpdatesTimestampsAndTruckStatus() {
    UUID driverId = UUID.randomUUID();
    UUID truckId = UUID.randomUUID();
    UUID scheduleId = UUID.randomUUID();
    AppUser driver = mock(AppUser.class);
    Truck truck = mock(Truck.class);
    RouteTemplate route = mock(RouteTemplate.class);
    Schedule schedule = new Schedule();
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    UserRepository users = mock(UserRepository.class);
    TransportOrderService transportOrders = mock(TransportOrderService.class);

    when(driver.getId()).thenReturn(driverId);
    when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(truck.getDriver()).thenReturn(driver);
    when(truck.getId()).thenReturn(truckId);
    when(truck.getStatus()).thenReturn(TruckStatus.AVAILABLE, TruckStatus.IN_USE);
    when(route.getId()).thenReturn(UUID.randomUUID());
    when(route.getName()).thenReturn("Route");
    schedule.setDriver(driver);
    schedule.setTruck(truck);
    schedule.setRoute(route);
    schedule.setScheduledAt(LocalDateTime.now());
    schedule.setScheduleSalary(BigDecimal.ZERO);
    schedule.setStatus(ApprovalStatus.APPROVED);

    OperationsService service =
        new OperationsService(
            null, schedules, null, null, null, users, null, null, null, new ScheduleMapper(),
            null, null, null, null, mock(ScheduleGoodsRepository.class), transportOrders);

    service.startJourney(scheduleId, "driver");
    assertNotNull(schedule.getStartAt());
    verify(truck).setStatus(TruckStatus.IN_USE);

    service.endJourney(scheduleId, "driver");
    assertNotNull(schedule.getEndAt());
    verify(truck).setStatus(TruckStatus.AVAILABLE);
    verify(transportOrders).ensureScheduleEventsComplete(scheduleId);
  }
}
