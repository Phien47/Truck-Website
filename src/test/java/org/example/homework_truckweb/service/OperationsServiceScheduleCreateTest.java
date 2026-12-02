package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.ScheduleRequest;
import org.example.homework_truckweb.api.dto.ScheduleResponse;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.mapper.ScheduleMapper;
import org.example.homework_truckweb.repository.RouteTemplateRepository;
import org.example.homework_truckweb.repository.InventoryTransactionRepository;
import org.example.homework_truckweb.repository.ScheduleRepository;
import org.example.homework_truckweb.repository.TruckRepository;
import org.example.homework_truckweb.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OperationsServiceScheduleCreateTest {
  @Test
  void managerCannotApprovePendingScheduleWithoutPositiveSalary() {
    UUID scheduleId = UUID.randomUUID();
    AppUser driver = mock(AppUser.class);
    Schedule schedule = mock(Schedule.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    InventoryTransactionRepository inventory = mock(InventoryTransactionRepository.class);

    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(schedule.getStatus()).thenReturn(ApprovalStatus.PENDING);
    when(schedule.getDriver()).thenReturn(driver);
    when(driver.getUsername()).thenReturn("driver");
    when(inventory.existsBySchedule_Id(scheduleId)).thenReturn(false);

    OperationsService service =
        new OperationsService(
            null, schedules, null, inventory, null, null, null, null, null, null, null, null);

    AppException exception =
        assertThrows(
            AppException.class,
            () -> service.scheduleStatus(scheduleId, ApprovalStatus.APPROVED, "manager"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(schedule, never()).setStatus(ApprovalStatus.APPROVED);
  }

  @Test
  void managerCannotApproveScheduleWithZeroSalaryEvenWhenInventoryIsLinked() {
    UUID scheduleId = UUID.randomUUID();
    AppUser driver = mock(AppUser.class);
    Schedule schedule = mock(Schedule.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    InventoryTransactionRepository inventory = mock(InventoryTransactionRepository.class);

    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(schedule.getStatus()).thenReturn(ApprovalStatus.PENDING);
    when(schedule.getDriver()).thenReturn(driver);
    when(driver.getUsername()).thenReturn("driver");
    when(schedule.getScheduleSalary()).thenReturn(BigDecimal.ZERO);
    when(inventory.existsBySchedule_Id(scheduleId)).thenReturn(true);

    OperationsService service =
        new OperationsService(
            null, schedules, null, inventory, null, null, null, null, null, null, null, null);

    AppException exception =
        assertThrows(
            AppException.class,
            () -> service.scheduleStatus(scheduleId, ApprovalStatus.APPROVED, "manager"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(schedule, never()).setStatus(ApprovalStatus.APPROVED);
  }

  @Test
  void managerCanCreateScheduleForDriverWithAssignedTruck() {
    UUID driverId = UUID.randomUUID();
    UUID truckId = UUID.randomUUID();
    UUID routeId = UUID.randomUUID();
    AppUser manager = mock(AppUser.class);
    AppUser driver = mock(AppUser.class);
    Truck truck = mock(Truck.class);
    RouteTemplate route = mock(RouteTemplate.class);
    Schedule schedule = mock(Schedule.class);
    ScheduleResponse response = mock(ScheduleResponse.class);
    ScheduleRequest request =
        new ScheduleRequest(routeId, truckId, driverId, LocalDateTime.now(), new BigDecimal("1200"), "");
    UserRepository users = mock(UserRepository.class);
    TruckRepository trucks = mock(TruckRepository.class);
    RouteTemplateRepository routes = mock(RouteTemplateRepository.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    ScheduleMapper scheduleMapper = mock(ScheduleMapper.class);

    when(manager.getRole()).thenReturn(Role.MANAGER);
    when(manager.getUsername()).thenReturn("manager");
    when(driver.getId()).thenReturn(driverId);
    when(driver.getRole()).thenReturn(Role.DRIVER);
    when(driver.getUsername()).thenReturn("driver");
    when(driver.isEnabled()).thenReturn(true);
    when(driver.isOnline()).thenReturn(true);
    when(users.findByUsername("manager")).thenReturn(Optional.of(manager));
    when(users.findById(driverId)).thenReturn(Optional.of(driver));
    when(trucks.findById(truckId)).thenReturn(Optional.of(truck));
    when(truck.getDriver()).thenReturn(driver);
    when(routes.findById(routeId)).thenReturn(Optional.of(route));
    when(scheduleMapper.toEntity(request, route, truck, driver)).thenReturn(schedule);
    when(schedules.save(schedule)).thenReturn(schedule);
    when(schedule.getDriver()).thenReturn(driver);
    when(scheduleMapper.toResponse(schedule)).thenReturn(response);

    OperationsService service =
        new OperationsService(
            routes, schedules, null, null, trucks, users, null, null, null, scheduleMapper,
            null, null);

    assertSame(response, service.scheduleCreate(request, "manager"));
    verify(scheduleMapper).toEntity(request, route, truck, driver);
    verify(schedule).setStatus(ApprovalStatus.PENDING);
    verify(schedule).setSubmittedAt(any(LocalDateTime.class));
  }

  @Test
  void adminCanCreateScheduleWithoutRouteAndUseCurrentTimeWhenOmitted() {
    UUID driverId = UUID.randomUUID();
    UUID truckId = UUID.randomUUID();
    AppUser admin = mock(AppUser.class);
    AppUser driver = mock(AppUser.class);
    Truck truck = mock(Truck.class);
    Schedule schedule = mock(Schedule.class);
    UserRepository users = mock(UserRepository.class);
    TruckRepository trucks = mock(TruckRepository.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    ScheduleMapper scheduleMapper = mock(ScheduleMapper.class);
    ScheduleRequest request =
        new ScheduleRequest(null, truckId, driverId, null, null, "");

    when(admin.getRole()).thenReturn(Role.ADMIN);
    when(admin.getUsername()).thenReturn("admin");
    when(driver.getId()).thenReturn(driverId);
    when(driver.getRole()).thenReturn(Role.DRIVER);
    when(driver.getUsername()).thenReturn("driver");
    when(driver.isEnabled()).thenReturn(true);
    when(driver.isOnline()).thenReturn(true);
    when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
    when(users.findById(driverId)).thenReturn(Optional.of(driver));
    when(trucks.findById(truckId)).thenReturn(Optional.of(truck));
    when(truck.getDriver()).thenReturn(driver);
    when(scheduleMapper.toEntity(any(ScheduleRequest.class), isNull(), eq(truck), eq(driver)))
        .thenReturn(schedule);
    when(schedules.save(schedule)).thenReturn(schedule);
    when(schedule.getDriver()).thenReturn(driver);
    when(scheduleMapper.toResponse(schedule)).thenReturn(mock(ScheduleResponse.class));

    OperationsService service =
        new OperationsService(
            null, schedules, null, null, trucks, users, null, null, null, scheduleMapper,
            null, null);

    LocalDateTime beforeCreate = LocalDateTime.now();
    service.scheduleCreate(request, "admin");
    LocalDateTime afterCreate = LocalDateTime.now();

    ArgumentCaptor<ScheduleRequest> requestCaptor = ArgumentCaptor.forClass(ScheduleRequest.class);
    verify(scheduleMapper).toEntity(requestCaptor.capture(), isNull(), eq(truck), eq(driver));
    assertTrue(
        !requestCaptor.getValue().scheduledAt().isBefore(beforeCreate)
            && !requestCaptor.getValue().scheduledAt().isAfter(afterCreate));
  }

  @Test
  void driverCannotCreateSchedules() {
    UUID driverId = UUID.randomUUID();
    UUID truckId = UUID.randomUUID();
    AppUser driver = mock(AppUser.class);
    Truck truck = mock(Truck.class);
    UserRepository users = mock(UserRepository.class);
    ScheduleRequest request =
        new ScheduleRequest(null, truckId, null, LocalDateTime.now(), null, "");

    when(driver.getId()).thenReturn(driverId);
    when(driver.getRole()).thenReturn(Role.DRIVER);
    when(driver.getUsername()).thenReturn("driver");
    when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
    OperationsService service =
        new OperationsService(
            null, null, null, null, null, users, null, null, null, null, null, null);

    AppException exception =
        assertThrows(AppException.class, () -> service.scheduleCreate(request, "driver"));
    assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
  }

  @Test
  void driverCannotSetScheduleSalary() {
    AppUser driver = mock(AppUser.class);
    UserRepository users = mock(UserRepository.class);
    when(driver.getRole()).thenReturn(Role.DRIVER);
    when(users.findByUsername("driver")).thenReturn(Optional.of(driver));
    ScheduleRequest request =
        new ScheduleRequest(null, UUID.randomUUID(), null, LocalDateTime.now(), BigDecimal.TEN, "");
    OperationsService service =
        new OperationsService(
            null, null, null, null, null, users, null, null, null, null, null, null);

    AppException exception =
        assertThrows(AppException.class, () -> service.scheduleCreate(request, "driver"));

    assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
  }

  @Test
  void managerCannotAssignScheduleToOfflineDriver() {
    UUID driverId = UUID.randomUUID();
    AppUser manager = mock(AppUser.class);
    AppUser driver = mock(AppUser.class);
    UserRepository users = mock(UserRepository.class);
    when(manager.getRole()).thenReturn(Role.MANAGER);
    when(manager.getUsername()).thenReturn("manager");
    when(users.findByUsername("manager")).thenReturn(Optional.of(manager));
    when(users.findById(driverId)).thenReturn(Optional.of(driver));
    when(driver.getRole()).thenReturn(Role.DRIVER);
    when(driver.isEnabled()).thenReturn(true);
    when(driver.isOnline()).thenReturn(false);
    ScheduleRequest request =
        new ScheduleRequest(null, UUID.randomUUID(), driverId, LocalDateTime.now(), null, "");
    OperationsService service =
        new OperationsService(
            null, null, null, null, null, users, null, null, null, null, null, null);

    AppException exception =
        assertThrows(AppException.class, () -> service.scheduleCreate(request, "manager"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
  }

  @Test
  void managerCanApproveScheduleWithSalaryAndNoGoods() {
    UUID scheduleId = UUID.randomUUID();
    Schedule schedule = mock(Schedule.class);
    AppUser driver = mock(AppUser.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    InventoryTransactionRepository inventory = mock(InventoryTransactionRepository.class);
    ScheduleMapper scheduleMapper = mock(ScheduleMapper.class);
    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(schedule.getStatus()).thenReturn(ApprovalStatus.PENDING);
    when(schedule.getDriver()).thenReturn(driver);
    when(schedule.getScheduleSalary()).thenReturn(BigDecimal.ONE);
    when(driver.getUsername()).thenReturn("driver");
    when(inventory.existsBySchedule_Id(scheduleId)).thenReturn(false);
    when(scheduleMapper.toResponse(schedule)).thenReturn(mock(ScheduleResponse.class));
    OperationsService service =
        new OperationsService(
            null, schedules, null, inventory, null, null, null, null, null, scheduleMapper, null, null);

    service.scheduleStatus(scheduleId, ApprovalStatus.APPROVED, "manager");

    verify(schedule).setStatus(ApprovalStatus.APPROVED);
  }

  @Test
  void managerCanUpdateSalaryBeforeApproval() {
    UUID scheduleId = UUID.randomUUID();
    AppUser manager = mock(AppUser.class);
    Schedule schedule = mock(Schedule.class);
    UserRepository users = mock(UserRepository.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    ScheduleMapper scheduleMapper = mock(ScheduleMapper.class);
    when(users.findByUsername("manager")).thenReturn(Optional.of(manager));
    when(manager.getRole()).thenReturn(Role.MANAGER);
    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(schedule.getStatus()).thenReturn(ApprovalStatus.PENDING);
    when(scheduleMapper.toResponse(schedule)).thenReturn(mock(ScheduleResponse.class));
    OperationsService service =
        new OperationsService(
            null, schedules, null, null, null, users, null, null, null, scheduleMapper, null, null);

    service.updateScheduleSalary(scheduleId, new BigDecimal("1250.00"), "manager");

    verify(schedule).setScheduleSalary(new BigDecimal("1250.00"));
  }

  @Test
  void managerCannotUpdateSalaryAfterApproval() {
    UUID scheduleId = UUID.randomUUID();
    AppUser manager = mock(AppUser.class);
    Schedule schedule = mock(Schedule.class);
    UserRepository users = mock(UserRepository.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    when(users.findByUsername("manager")).thenReturn(Optional.of(manager));
    when(manager.getRole()).thenReturn(Role.MANAGER);
    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(schedule.getStatus()).thenReturn(ApprovalStatus.APPROVED);
    OperationsService service =
        new OperationsService(
            null, schedules, null, null, null, users, null, null, null, null, null, null);

    AppException exception =
        assertThrows(
            AppException.class,
            () -> service.updateScheduleSalary(scheduleId, BigDecimal.TEN, "manager"));

    assertEquals(ErrorCode.BAD_REQUEST, exception.getErrorCode());
    verify(schedule, never()).setScheduleSalary(any());
  }

  @Test
  void managerCannotCreateScheduleWithTruckAssignedToAnotherDriver() {
    UUID driverId = UUID.randomUUID();
    UUID truckId = UUID.randomUUID();
    AppUser manager = mock(AppUser.class);
    AppUser selectedDriver = mock(AppUser.class);
    AppUser assignedDriver = mock(AppUser.class);
    Truck truck = mock(Truck.class);
    ScheduleRequest request =
        new ScheduleRequest(UUID.randomUUID(), truckId, driverId, LocalDateTime.now(), null, "");
    UserRepository users = mock(UserRepository.class);
    TruckRepository trucks = mock(TruckRepository.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);

    when(manager.getRole()).thenReturn(Role.MANAGER);
    when(users.findByUsername("manager")).thenReturn(Optional.of(manager));
    when(users.findById(driverId)).thenReturn(Optional.of(selectedDriver));
    when(selectedDriver.getRole()).thenReturn(Role.DRIVER);
    when(selectedDriver.getId()).thenReturn(driverId);
    when(selectedDriver.isEnabled()).thenReturn(true);
    when(selectedDriver.isOnline()).thenReturn(true);
    when(trucks.findById(truckId)).thenReturn(Optional.of(truck));
    when(truck.getDriver()).thenReturn(assignedDriver);
    when(assignedDriver.getId()).thenReturn(UUID.randomUUID());

    OperationsService service =
        new OperationsService(
            null, schedules, null, null, trucks, users, null, null, null, null, null, null);

    AppException exception =
        assertThrows(AppException.class, () -> service.scheduleCreate(request, "manager"));

    assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
    verify(schedules, never()).save(any());
  }
}
