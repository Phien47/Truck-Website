package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.InventoryRequest;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.ApprovalStatus;
import org.example.homework_truckweb.domain.Goods;
import org.example.homework_truckweb.domain.InventoryDirection;
import org.example.homework_truckweb.domain.InventoryTransaction;
import org.example.homework_truckweb.domain.Location;
import org.example.homework_truckweb.domain.LocationStatus;
import org.example.homework_truckweb.domain.LocationType;
import org.example.homework_truckweb.domain.RouteTemplate;
import org.example.homework_truckweb.domain.Schedule;
import org.example.homework_truckweb.mapper.InventoryMapper;
import org.example.homework_truckweb.repository.LocationRepository;
import org.example.homework_truckweb.repository.ScheduleRepository;
import org.example.homework_truckweb.repository.InventoryTransactionRepository;
import org.example.homework_truckweb.repository.UserRepository;
import org.example.homework_truckweb.repository.GoodsRepository;
import org.junit.jupiter.api.Test;

class OperationsServiceInventoryTest {
  @Test
  void createInventoryTransactionLeavesScheduleAndLocationsUnassigned() {
    UUID goodsId = UUID.randomUUID();
    AppUser responsible = mock(AppUser.class);
    Goods goodsItem = mock(Goods.class);
    InventoryTransactionRepository inventory = mock(InventoryTransactionRepository.class);
    UserRepository users = mock(UserRepository.class);
    GoodsRepository goods = mock(GoodsRepository.class);
    when(goods.findById(goodsId)).thenReturn(Optional.of(goodsItem));
    when(goodsItem.getId()).thenReturn(goodsId);
    when(goodsItem.getName()).thenReturn("Diesel");
    when(users.findByUsername("admin")).thenReturn(Optional.of(responsible));
    when(inventory.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    OperationsService service =
        new OperationsService(
            null, null, null, inventory, null, users,
            null, null, null, null, null, new InventoryMapper(), null, goods);
    InventoryRequest request =
        new InventoryRequest(
            InventoryDirection.INBOUND,
            goodsId,
            BigDecimal.ONE);

    var response = service.inventoryCreate(request, "admin");

    assertEquals(goodsId, response.goodsId());
    assertNull(response.scheduleId());
    assertNull(response.originLocationId());
    assertNull(response.destinationLocationId());
    verify(inventory).save(argThat(transaction ->
        transaction.getSchedule() == null
            && transaction.getOriginLocation() == null
            && transaction.getDestinationLocation() == null));
  }

  @Test
  void assigningScheduleDerivesRouteAndLocationsFromScheduleRoute() {
    UUID transactionId = UUID.randomUUID();
    UUID scheduleId = UUID.randomUUID();
    UUID goodsId = UUID.randomUUID();
    UUID originId = UUID.randomUUID();
    UUID destinationId = UUID.randomUUID();
    AppUser responsible = mock(AppUser.class);
    Goods goodsItem = mock(Goods.class);
    InventoryTransaction transaction = new InventoryTransaction();
    Schedule linkedSchedule = mock(Schedule.class);
    RouteTemplate route = mock(RouteTemplate.class);
    Location origin = mock(Location.class);
    Location destination = mock(Location.class);
    InventoryTransactionRepository inventory = mock(InventoryTransactionRepository.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    UserRepository users = mock(UserRepository.class);
    LocationRepository locations = mock(LocationRepository.class);

    when(inventory.findById(transactionId)).thenReturn(Optional.of(transaction));
    when(inventory.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    when(schedules.findById(scheduleId)).thenReturn(Optional.of(linkedSchedule));
    when(locations.findById(originId)).thenReturn(Optional.of(origin));
    when(locations.findById(destinationId)).thenReturn(Optional.of(destination));
    when(users.findByUsername("admin")).thenReturn(Optional.of(responsible));
    when(linkedSchedule.getId()).thenReturn(scheduleId);
    when(linkedSchedule.getStatus()).thenReturn(ApprovalStatus.PENDING);
    when(linkedSchedule.getRoute()).thenReturn(route);
    when(route.getName()).thenReturn("Supplier A - Warehouse A");
    when(route.getOriginLocation()).thenReturn(origin);
    when(route.getDestinationLocation()).thenReturn(destination);
    when(origin.getId()).thenReturn(originId);
    when(origin.getStatus()).thenReturn(LocationStatus.ACTIVE);
    when(origin.getLocationType()).thenReturn(LocationType.SUPPLIER);
    when(origin.getLocationName()).thenReturn("Supplier A");
    when(origin.getProvince()).thenReturn("Ha Noi");
    when(destination.getId()).thenReturn(destinationId);
    when(destination.getStatus()).thenReturn(LocationStatus.ACTIVE);
    when(destination.getLocationType()).thenReturn(LocationType.WAREHOUSE);
    when(destination.getLocationName()).thenReturn("Warehouse A");
    when(destination.getProvince()).thenReturn("Hai Phong");
    transaction.setDirection(InventoryDirection.INBOUND);
    transaction.setGoods(goodsItem);
    transaction.setQuantity(BigDecimal.ONE);
    transaction.setOccurredAt(LocalDateTime.now());
    transaction.setResponsible(responsible);
    when(goodsItem.getId()).thenReturn(goodsId);
    when(goodsItem.getName()).thenReturn("Diesel");

    OperationsService service =
        new OperationsService(
            null, schedules, null, inventory, null, users,
            null, null, null, null, null, new InventoryMapper(), locations, null);

    var response = service.assignInventorySchedule(transactionId, scheduleId);

    assertEquals(scheduleId, response.scheduleId());
    assertEquals("Supplier A - Warehouse A", response.routeName());
    assertEquals(originId, response.originLocationId());
    assertEquals(destinationId, response.destinationLocationId());
    assertEquals(linkedSchedule, transaction.getSchedule());
    assertEquals(origin, transaction.getOriginLocation());
    assertEquals(destination, transaction.getDestinationLocation());
  }
}
