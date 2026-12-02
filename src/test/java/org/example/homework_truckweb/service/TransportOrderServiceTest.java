package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;
import java.util.UUID;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

class TransportOrderServiceTest {
  @Test
  void assigningOrderToRouteLessPendingScheduleSetsMatchingRoute() {
    UUID scheduleId = UUID.randomUUID();
    UUID orderId = UUID.randomUUID();
    Location origin = location(LocationType.SUPPLIER, LocationStatus.ACTIVE);
    Location destination = location(LocationType.WAREHOUSE, LocationStatus.ACTIVE);
    when(origin.getLocationName()).thenReturn("Supplier A");
    when(destination.getLocationName()).thenReturn("Warehouse A");
    TransportOrder order = mock(TransportOrder.class);
    when(order.getId()).thenReturn(orderId);
    when(order.getOriginLocation()).thenReturn(origin);
    when(order.getDestinationLocation()).thenReturn(destination);
    Schedule schedule = new Schedule();
    schedule.setStatus(ApprovalStatus.PENDING);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(schedules.save(schedule)).thenReturn(schedule);
    TransportOrderRepository orders = mock(TransportOrderRepository.class);
    when(orders.findById(orderId)).thenReturn(Optional.of(order));
    ScheduleGoodsRepository assignments = mock(ScheduleGoodsRepository.class);
    when(assignments.existsByTransportOrder_Id(orderId)).thenReturn(false);
    when(assignments.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    RouteTemplateRepository routes = mock(RouteTemplateRepository.class);
    when(routes.findByOriginLocation_IdAndDestinationLocation_IdAndActiveTrue(
        origin.getId(), destination.getId())).thenReturn(Optional.empty());
    when(routes.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    TransportOrderService service = new TransportOrderService(
        orders, assignments, mock(InventoryEventRepository.class), mock(GoodsRepository.class),
        mock(LocationRepository.class), schedules, routes);

    service.assign(new org.example.homework_truckweb.api.dto.ScheduleGoodsRequest(scheduleId, orderId));

    assertEquals(origin, schedule.getRoute().getOriginLocation());
    assertEquals(destination, schedule.getRoute().getDestinationLocation());
    verify(schedules).save(schedule);
  }

  @Test
  void recordsInboundJourneyTransactionsInOrderAndCompletesGoodsOnUnload() {
    UUID scheduleId = UUID.randomUUID();
    UUID orderId = UUID.randomUUID();
    Location origin = location(LocationType.SUPPLIER, LocationStatus.ACTIVE);
    UUID originId = UUID.randomUUID();
    when(origin.getId()).thenReturn(originId);
    Location destination = location(LocationType.WAREHOUSE, LocationStatus.ACTIVE);
    UUID destinationId = UUID.randomUUID();
    when(destination.getId()).thenReturn(destinationId);
    Goods goodsItem = mock(Goods.class);
    when(goodsItem.getName()).thenReturn("Rice");
    TransportOrder order = mock(TransportOrder.class);
    when(order.getId()).thenReturn(orderId);
    when(order.getGoods()).thenReturn(goodsItem);
    when(order.getDirection()).thenReturn(TransportDirection.INBOUND);
    when(order.getOriginLocation()).thenReturn(origin);
    when(order.getDestinationLocation()).thenReturn(destination);
    Schedule schedule = mock(Schedule.class);
    when(schedule.getId()).thenReturn(scheduleId);
    ScheduleGoods assignment = mock(ScheduleGoods.class);
    when(assignment.getSchedule()).thenReturn(schedule);
    when(assignment.getTransportOrder()).thenReturn(order);
    ScheduleGoodsRepository assignments = mock(ScheduleGoodsRepository.class);
    when(assignments.findByTransportOrderIdForUpdate(orderId)).thenReturn(Optional.of(assignment));
    LocationRepository locations = mock(LocationRepository.class);
    when(locations.findById(originId)).thenReturn(Optional.of(origin));
    when(locations.findById(destinationId)).thenReturn(Optional.of(destination));
    InventoryEventRepository events = mock(InventoryEventRepository.class);
    List<InventoryEvent> recordedEvents = new ArrayList<>();
    when(events.findAllByTransportOrder_IdOrderByCreatedAtAsc(orderId))
        .thenAnswer(invocation -> new ArrayList<>(recordedEvents));
    when(events.save(any())).thenAnswer(invocation -> {
      InventoryEvent event = invocation.getArgument(0);
      recordedEvents.add(event);
      return event;
    });
    TransportOrderService service = new TransportOrderService(
        mock(TransportOrderRepository.class), assignments, events, mock(GoodsRepository.class),
        locations, mock(ScheduleRepository.class));

    assertThrows(
        AppException.class,
        () -> service.recordScheduleEvent(scheduleId, orderId, InventoryTransactionType.RECEIPT));
    service.recordScheduleEvent(scheduleId, orderId, InventoryTransactionType.LOAD);
    service.recordScheduleEvent(scheduleId, orderId, InventoryTransactionType.RECEIPT);
    var finalEvent =
        service.recordScheduleEvent(scheduleId, orderId, InventoryTransactionType.UNLOAD);

    assertEquals(3, recordedEvents.size());
    assertEquals(InventoryTransactionType.LOAD, recordedEvents.get(0).getTransactionType());
    assertEquals(InventoryTransactionType.RECEIPT, recordedEvents.get(1).getTransactionType());
    assertEquals(InventoryTransactionType.UNLOAD, finalEvent.transactionType());
    assertEquals(destinationId, finalEvent.destinationLocationId());
    assertNotNull(finalEvent.createAt());
    verify(assignment).setStatus(ScheduleGoodsStatus.COMPLETE);
    verify(assignments).save(assignment);
  }

  @Test
  void requiresAllJourneyEventsBeforeEndingSchedule() {
    UUID scheduleId = UUID.randomUUID();
    UUID orderId = UUID.randomUUID();
    Goods goodsItem = mock(Goods.class);
    TransportOrder order = order(
        goodsItem, TransportDirection.INBOUND, "2", location(LocationType.SUPPLIER, LocationStatus.ACTIVE),
        location(LocationType.WAREHOUSE, LocationStatus.ACTIVE));
    when(order.getId()).thenReturn(orderId);
    ScheduleGoods assignment = assignment(order);
    ScheduleGoodsRepository assignments = mock(ScheduleGoodsRepository.class);
    when(assignments.findAllBySchedule_Id(scheduleId)).thenReturn(List.of(assignment));
    InventoryEventRepository events = mock(InventoryEventRepository.class);
    when(events.findAllByTransportOrder_IdOrderByCreatedAtAsc(orderId)).thenReturn(List.of());
    TransportOrderService service = new TransportOrderService(
        mock(TransportOrderRepository.class), assignments, events, mock(GoodsRepository.class),
        mock(LocationRepository.class), mock(ScheduleRepository.class));

    assertThrows(AppException.class, () -> service.ensureScheduleEventsComplete(scheduleId));
  }

  @Test
  void balancesCountCompletedWarehouseMovesAndIgnoreDeliveryAndShippingOrders() {
    UUID goodsId = UUID.randomUUID();
    Location warehouseA = location(LocationType.WAREHOUSE, LocationStatus.ACTIVE);
    Location warehouseB = location(LocationType.WAREHOUSE, LocationStatus.ACTIVE);
    when(warehouseA.getLocationName()).thenReturn("Warehouse A");
    when(warehouseB.getLocationName()).thenReturn("Warehouse B");
    Goods goodsItem = mock(Goods.class);
    when(goodsItem.getId()).thenReturn(goodsId);
    when(goodsItem.getName()).thenReturn("Rice");

    ScheduleGoodsRepository assignments = mock(ScheduleGoodsRepository.class);
    GoodsRepository goods = mock(GoodsRepository.class);
    LocationRepository locations = mock(LocationRepository.class);
    when(goods.findAll(any(Sort.class))).thenReturn(List.of(goodsItem));
    when(locations.findAll()).thenReturn(List.of(warehouseA, warehouseB));
    List<ScheduleGoods> completedAssignments = List.of(
        assignment(order(goodsItem, TransportDirection.INBOUND, "10", null, warehouseA)),
        assignment(order(goodsItem, TransportDirection.OUTBOUND, "3", warehouseA, null)),
        assignment(order(goodsItem, TransportDirection.TRANSFER, "4", warehouseA, warehouseB)),
        assignment(order(goodsItem, TransportDirection.DELIVERY, "7", null, null)));
    List<ScheduleGoods> shippingAssignments = List.of(
        assignment(order(goodsItem, TransportDirection.TRANSFER, "2", warehouseA, warehouseB)));
    when(assignments.findAllByStatus(ScheduleGoodsStatus.COMPLETE)).thenReturn(completedAssignments);
    when(assignments.findAllByStatus(ScheduleGoodsStatus.ON_SHIPPING)).thenReturn(shippingAssignments);

    TransportOrderService service = service(assignments, goods, locations);

    var balances = service.balances(PageRequest.of(0, 20)).getContent();

    assertEquals(2, balances.size());
    assertEquals(0, new BigDecimal("1").compareTo(balances.get(0).quantity()));
    assertEquals(0, new BigDecimal("4").compareTo(balances.get(1).quantity()));
    verify(assignments).findAllByStatus(ScheduleGoodsStatus.COMPLETE);
    verify(assignments).findAllByStatus(ScheduleGoodsStatus.ON_SHIPPING);
  }

  @Test
  void rejectsInventoryEventThatDoesNotMatchTheOrder() {
    UUID orderId = UUID.randomUUID();
    TransportOrder order = mock(TransportOrder.class);
    when(order.getDirection()).thenReturn(TransportDirection.DELIVERY);
    TransportOrderRepository orders = mock(TransportOrderRepository.class);
    when(orders.findById(orderId)).thenReturn(java.util.Optional.of(order));
    InventoryEventRepository events = mock(InventoryEventRepository.class);
    TransportOrderService service = new TransportOrderService(
        orders, mock(ScheduleGoodsRepository.class), events, mock(GoodsRepository.class),
        mock(LocationRepository.class), mock(ScheduleRepository.class));

    assertThrows(AppException.class, () -> service.createEvent(
        orderId,
        new org.example.homework_truckweb.api.dto.InventoryEventRequest(
            InventoryTransactionType.RECEIPT, null, null)));

    verify(events, never()).save(any());
  }

  @Test
  void recordsTruckDeliveryToCustomerForAnOutboundOrder() {
    UUID orderId = UUID.randomUUID();
    UUID customerId = UUID.randomUUID();
    Goods goodsItem = mock(Goods.class);
    Location customer = location(LocationType.CUSTOMER, LocationStatus.ACTIVE);
    when(customer.getId()).thenReturn(customerId);
    TransportOrder order = mock(TransportOrder.class);
    when(order.getId()).thenReturn(orderId);
    when(order.getGoods()).thenReturn(goodsItem);
    when(goodsItem.getName()).thenReturn("Rice");
    when(order.getDirection()).thenReturn(TransportDirection.OUTBOUND);
    when(order.getDestinationLocation()).thenReturn(customer);
    TransportOrderRepository orders = mock(TransportOrderRepository.class);
    when(orders.findById(orderId)).thenReturn(java.util.Optional.of(order));
    LocationRepository locations = mock(LocationRepository.class);
    when(locations.findById(customerId)).thenReturn(java.util.Optional.of(customer));
    InventoryEventRepository events = mock(InventoryEventRepository.class);
    when(events.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    TransportOrderService service = new TransportOrderService(
        orders, mock(ScheduleGoodsRepository.class), events, mock(GoodsRepository.class),
        locations, mock(ScheduleRepository.class));

    var response = service.createEvent(
        orderId,
        new org.example.homework_truckweb.api.dto.InventoryEventRequest(
            InventoryTransactionType.DELIVERY, null, customerId));

    assertEquals(InventoryTransactionType.DELIVERY, response.transactionType());
    assertEquals(customerId, response.destinationLocationId());
  }

  private static TransportOrderService service(
      ScheduleGoodsRepository assignments, GoodsRepository goods, LocationRepository locations) {
    return new TransportOrderService(
        mock(TransportOrderRepository.class), assignments, mock(InventoryEventRepository.class),
        goods, locations, mock(ScheduleRepository.class));
  }

  private static ScheduleGoods assignment(TransportOrder order) {
    ScheduleGoods assignment = mock(ScheduleGoods.class);
    when(assignment.getTransportOrder()).thenReturn(order);
    return assignment;
  }

  private static TransportOrder order(
      Goods goods, TransportDirection direction, String quantity, Location origin, Location destination) {
    TransportOrder order = mock(TransportOrder.class);
    when(order.getGoods()).thenReturn(goods);
    when(order.getDirection()).thenReturn(direction);
    when(order.getQuantity()).thenReturn(new BigDecimal(quantity));
    when(order.getOriginLocation()).thenReturn(origin);
    when(order.getDestinationLocation()).thenReturn(destination);
    return order;
  }

  private static Location location(LocationType type, LocationStatus status) {
    Location location = mock(Location.class);
    when(location.getId()).thenReturn(UUID.randomUUID());
    when(location.getLocationType()).thenReturn(type);
    when(location.getStatus()).thenReturn(status);
    return location;
  }
}
