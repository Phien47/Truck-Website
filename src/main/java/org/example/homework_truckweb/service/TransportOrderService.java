package org.example.homework_truckweb.service;

import java.math.BigDecimal;
import java.util.*;
import org.example.homework_truckweb.api.dto.*;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TransportOrderService {
  private final TransportOrderRepository orders;
  private final ScheduleGoodsRepository scheduleGoods;
  private final InventoryEventRepository inventoryEvents;
  private final GoodsRepository goods;
  private final LocationRepository locations;
  private final ScheduleRepository schedules;
  private final RouteTemplateRepository routes;

  @Autowired
  public TransportOrderService(
      TransportOrderRepository orders,
      ScheduleGoodsRepository scheduleGoods,
      InventoryEventRepository inventoryEvents,
      GoodsRepository goods,
      LocationRepository locations,
      ScheduleRepository schedules,
      RouteTemplateRepository routes) {
    this.orders = orders;
    this.scheduleGoods = scheduleGoods;
    this.inventoryEvents = inventoryEvents;
    this.goods = goods;
    this.locations = locations;
    this.schedules = schedules;
    this.routes = routes;
  }

  public TransportOrderService(
      TransportOrderRepository orders,
      ScheduleGoodsRepository scheduleGoods,
      InventoryEventRepository inventoryEvents,
      GoodsRepository goods,
      LocationRepository locations,
      ScheduleRepository schedules) {
    this(orders, scheduleGoods, inventoryEvents, goods, locations, schedules, null);
  }

  public Page<TransportOrderResponse> orders(Pageable pageable) {
    return orders.findAll(pageable).map(this::orderResponse);
  }

  public TransportOrderResponse createOrder(TransportOrderRequest request) {
    Goods goodsItem = goods.findById(request.goodsId())
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Goods not found: " + request.goodsId()));
    Location origin = activeLocation(request.originLocationId());
    Location destination = activeLocation(request.destinationLocationId());
    validateDirection(request.direction(), origin, destination);
    TransportOrder order = new TransportOrder();
    order.setGoods(goodsItem);
    order.setQuantity(request.quantity());
    order.setOriginLocation(origin);
    order.setDestinationLocation(destination);
    order.setDirection(request.direction());
    return orderResponse(orders.save(order));
  }

  public Page<ScheduleGoodsResponse> assignments(Pageable pageable) {
    return scheduleGoods.findAll(pageable).map(this::assignmentResponse);
  }

  public ScheduleGoodsResponse assign(ScheduleGoodsRequest request) {
    Schedule schedule = schedules.findById(request.scheduleId())
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Schedule not found: " + request.scheduleId()));
    TransportOrder order = orders.findById(request.transportOrderId())
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Transport order not found: " + request.transportOrderId()));
    if (schedule.getStatus() != ApprovalStatus.PENDING) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Goods can only be assigned to a pending schedule");
    }
    if (scheduleGoods.existsBySchedule_Id(schedule.getId())) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "A schedule can have only one transport order");
    }
    RouteTemplate route = schedule.getRoute();
    if (route == null) {
      route = routeForOrder(order);
      schedule.setRoute(route);
      schedules.save(schedule);
    }
    if (!route.getOriginLocation().getId().equals(order.getOriginLocation().getId())
        || !route.getDestinationLocation().getId().equals(order.getDestinationLocation().getId())) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The schedule route must match the transport order locations");
    }
    if (scheduleGoods.existsByTransportOrder_Id(order.getId())) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The transport order is already assigned to a schedule");
    }
    ScheduleGoods assignment = new ScheduleGoods();
    assignment.setSchedule(schedule);
    assignment.setTransportOrder(order);
    return assignmentResponse(scheduleGoods.save(assignment));
  }

  public InventoryEventResponse recordScheduleEvent(
      UUID scheduleId, UUID orderId, InventoryTransactionType transactionType) {
    ScheduleGoods assignment = scheduleGoods.findByTransportOrderIdForUpdate(orderId)
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Transport order is not assigned to a schedule"));
    if (!assignment.getSchedule().getId().equals(scheduleId)) {
      throw new AppException(ErrorCode.FORBIDDEN, "The transport order is not assigned to this schedule");
    }
    if (assignment.getStatus() == ScheduleGoodsStatus.COMPLETE) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The transport order is already complete");
    }
    TransportOrder order = assignment.getTransportOrder();
    List<InventoryTransactionType> steps = journeySteps(order.getDirection());
    List<InventoryEvent> recordedEvents =
        inventoryEvents.findAllByTransportOrder_IdOrderByCreatedAtAsc(orderId);
    int nextStep = nextJourneyStep(recordedEvents, steps);
    if (nextStep == steps.size()) {
      throw new AppException(ErrorCode.BAD_REQUEST, "All journey transactions are already recorded");
    }
    InventoryTransactionType expected = steps.get(nextStep);
    if (transactionType != expected) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Record " + expected + " before " + transactionType);
    }

    Location origin = null;
    Location destination = null;
    switch (transactionType) {
      case LOAD -> origin = activeLocation(order.getOriginLocation().getId());
      case UNLOAD -> destination = activeLocation(order.getDestinationLocation().getId());
      case RECEIPT, ISSUE, TRANSFER -> {
        origin = activeLocation(order.getOriginLocation().getId());
        destination = activeLocation(order.getDestinationLocation().getId());
      }
      case DELIVERY -> destination = activeLocation(order.getDestinationLocation().getId());
    }
    InventoryEventResponse response = saveEvent(order, transactionType, origin, destination);
    if (nextStep == steps.size() - 1) {
      assignment.setStatus(ScheduleGoodsStatus.COMPLETE);
      scheduleGoods.save(assignment);
    }
    return response;
  }

  public void ensureScheduleEventsComplete(UUID scheduleId) {
    for (ScheduleGoods assignment : scheduleGoods.findAllBySchedule_Id(scheduleId)) {
      TransportOrder order = assignment.getTransportOrder();
      List<InventoryTransactionType> steps = journeySteps(order.getDirection());
      List<InventoryEvent> recordedEvents =
          inventoryEvents.findAllByTransportOrder_IdOrderByCreatedAtAsc(order.getId());
      if (nextJourneyStep(recordedEvents, steps) != steps.size()) {
        throw new AppException(
            ErrorCode.BAD_REQUEST, "Record all required inventory transactions before ending the journey");
      }
    }
  }

  public ScheduleGoodsResponse updateAssignmentStatus(UUID id, ScheduleGoodsStatus status) {
    ScheduleGoods assignment = scheduleGoods.findById(id)
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Schedule goods assignment not found: " + id));
    if (status != ScheduleGoodsStatus.COMPLETE) {
      throw new AppException(ErrorCode.BAD_REQUEST, "An assignment can only be marked complete");
    }
    assignment.setStatus(status);
    return assignmentResponse(assignment);
  }

  public Page<InventoryEventResponse> events(Pageable pageable) {
    return inventoryEvents.findAll(pageable).map(this::eventResponse);
  }

  public List<InventoryEventResponse> eventsForOrder(UUID orderId) {
    if (!orders.existsById(orderId)) {
      throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Transport order not found: " + orderId);
    }
    return inventoryEvents.findAllByTransportOrder_IdOrderByCreatedAtAsc(orderId).stream()
        .map(this::eventResponse)
        .toList();
  }

  public InventoryEventResponse createEvent(
      UUID orderId, InventoryEventRequest request) {
    TransportOrder order = orders.findById(orderId)
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Transport order not found: " + orderId));
    Location origin = request.originLocationId() == null ? null : activeLocation(request.originLocationId());
    Location destination = request.destinationLocationId() == null ? null : activeLocation(request.destinationLocationId());
    return saveEvent(order, request.transactionType(), origin, destination);
  }

  private InventoryEventResponse saveEvent(
      TransportOrder order,
      InventoryTransactionType transactionType,
      Location origin,
      Location destination) {
    validateEvent(order, transactionType, origin, destination);
    InventoryEvent event = new InventoryEvent();
    event.setTransportOrder(order);
    event.setTransactionType(transactionType);
    event.setOriginLocation(origin);
    event.setDestinationLocation(destination);
    return eventResponse(inventoryEvents.save(event));
  }

  private RouteTemplate routeForOrder(TransportOrder order) {
    if (routes == null) {
      throw new AppException(ErrorCode.BAD_REQUEST, "No route is assigned to this schedule");
    }
    Location origin = order.getOriginLocation();
    Location destination = order.getDestinationLocation();
    return routes
        .findByOriginLocation_IdAndDestinationLocation_IdAndActiveTrue(
            origin.getId(), destination.getId())
        .orElseGet(
            () -> {
              RouteTemplate route = new RouteTemplate();
              route.setName(origin.getLocationName() + " - " + destination.getLocationName());
              route.setOriginLocation(origin);
              route.setDestinationLocation(destination);
              route.setActive(true);
              return routes.save(route);
            });
  }

  public Page<WarehouseInventoryBalanceResponse> balances(Pageable pageable) {
    List<Location> warehouses = locations.findAll().stream()
        .filter(location -> location.getLocationType() == LocationType.WAREHOUSE
            && location.getStatus() == LocationStatus.ACTIVE)
        .toList();
    List<Goods> goodsList = goods.findAll(org.springframework.data.domain.Sort.by("name"));
    Map<String, BigDecimal> totals = new HashMap<>();
    for (Goods item : goodsList) {
      for (Location warehouse : warehouses) {
        totals.put(balanceKey(item.getId(), warehouse.getId()), BigDecimal.ZERO);
      }
    }
    for (ScheduleGoods assignment : scheduleGoods.findAllByStatus(ScheduleGoodsStatus.COMPLETE)) {
      TransportOrder order = assignment.getTransportOrder();
      BigDecimal quantity = order.getQuantity();
      switch (order.getDirection()) {
        case INBOUND -> addBalance(totals, order.getGoods().getId(), order.getDestinationLocation(), quantity);
        case OUTBOUND -> addBalance(totals, order.getGoods().getId(), order.getOriginLocation(), quantity.negate());
        case TRANSFER -> {
          addBalance(totals, order.getGoods().getId(), order.getOriginLocation(), quantity.negate());
          addBalance(totals, order.getGoods().getId(), order.getDestinationLocation(), quantity);
        }
        case DELIVERY -> { }
      }
    }
    for (ScheduleGoods assignment : scheduleGoods.findAllByStatus(ScheduleGoodsStatus.ON_SHIPPING)) {
      TransportOrder order = assignment.getTransportOrder();
      if (order.getDirection() == TransportDirection.TRANSFER) {
        addBalance(totals, order.getGoods().getId(), order.getOriginLocation(), order.getQuantity().negate());
      }
    }
    List<WarehouseInventoryBalanceResponse> rows = new ArrayList<>();
    for (Goods item : goodsList) {
      for (Location warehouse : warehouses) {
        rows.add(new WarehouseInventoryBalanceResponse(
            item.getId(), item.getName(), warehouse.getId(), warehouse.getLocationName(),
            totals.get(balanceKey(item.getId(), warehouse.getId()))));
      }
    }
    rows.sort(Comparator.comparing(WarehouseInventoryBalanceResponse::goodsName)
        .thenComparing(WarehouseInventoryBalanceResponse::locationName));
    int start = (int) Math.min(pageable.getOffset(), rows.size());
    int end = (int) Math.min(start + pageable.getPageSize(), rows.size());
    return new PageImpl<>(rows.subList(start, end), pageable, rows.size());
  }

  private void validateDirection(TransportDirection direction, Location origin, Location destination) {
    boolean valid = switch (direction) {
      case INBOUND -> origin.getLocationType() == LocationType.SUPPLIER
          && destination.getLocationType() == LocationType.WAREHOUSE;
      case OUTBOUND -> origin.getLocationType() == LocationType.WAREHOUSE
          && destination.getLocationType() == LocationType.CUSTOMER;
      case TRANSFER -> origin.getLocationType() == LocationType.WAREHOUSE
          && destination.getLocationType() == LocationType.WAREHOUSE
          && !origin.getId().equals(destination.getId());
      case DELIVERY -> origin.getLocationType() == LocationType.SUPPLIER
          && destination.getLocationType() == LocationType.CUSTOMER;
    };
    if (!valid) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The selected locations do not match the transport direction");
    }
  }

  private void validateEvent(
      TransportOrder order, InventoryTransactionType type, Location origin, Location destination) {
    Location orderOrigin = order.getOriginLocation();
    Location orderDestination = order.getDestinationLocation();
    boolean matchesOrder =
        switch (type) {
          case RECEIPT -> order.getDirection() == TransportDirection.INBOUND
              && same(origin, orderOrigin) && same(destination, orderDestination);
          case ISSUE -> order.getDirection() == TransportDirection.OUTBOUND
              && same(origin, orderOrigin) && same(destination, orderDestination);
          case TRANSFER -> order.getDirection() == TransportDirection.TRANSFER
              && same(origin, orderOrigin) && same(destination, orderDestination);
          case LOAD -> (order.getDirection() == TransportDirection.INBOUND
                  || order.getDirection() == TransportDirection.OUTBOUND
                  || order.getDirection() == TransportDirection.TRANSFER
                  || order.getDirection() == TransportDirection.DELIVERY)
              && same(origin, orderOrigin) && destination == null;
          case UNLOAD -> (order.getDirection() == TransportDirection.INBOUND
                  || order.getDirection() == TransportDirection.TRANSFER
                  || order.getDirection() == TransportDirection.DELIVERY)
              && origin == null && same(destination, orderDestination);
          case DELIVERY -> order.getDirection() == TransportDirection.OUTBOUND
              && origin == null && same(destination, orderDestination);
        };
    if (!matchesOrder) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The transaction type and locations do not match the transport order");
    }
  }

  private List<InventoryTransactionType> journeySteps(TransportDirection direction) {
    return switch (direction) {
      case INBOUND -> List.of(
          InventoryTransactionType.LOAD,
          InventoryTransactionType.RECEIPT,
          InventoryTransactionType.UNLOAD);
      case OUTBOUND -> List.of(
          InventoryTransactionType.LOAD,
          InventoryTransactionType.ISSUE,
          InventoryTransactionType.DELIVERY);
      case TRANSFER -> List.of(
          InventoryTransactionType.LOAD,
          InventoryTransactionType.TRANSFER,
          InventoryTransactionType.UNLOAD);
      case DELIVERY -> List.of(
          InventoryTransactionType.LOAD,
          InventoryTransactionType.DELIVERY,
          InventoryTransactionType.UNLOAD);
    };
  }

  private int nextJourneyStep(
      List<InventoryEvent> recordedEvents, List<InventoryTransactionType> steps) {
    if (recordedEvents.size() > steps.size()) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The transport order has unexpected journey transactions");
    }
    for (int index = 0; index < recordedEvents.size(); index++) {
      if (recordedEvents.get(index).getTransactionType() != steps.get(index)) {
        throw new AppException(ErrorCode.BAD_REQUEST, "Journey transactions must be recorded in order");
      }
    }
    return recordedEvents.size();
  }

  private boolean same(Location left, Location right) {
    return left != null && right != null && left.getId().equals(right.getId());
  }

  private Location activeLocation(UUID id) {
    Location location = locations.findById(id)
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Location not found: " + id));
    if (location.getStatus() != LocationStatus.ACTIVE) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Inactive locations cannot be selected");
    }
    return location;
  }

  private void addBalance(Map<String, BigDecimal> totals, UUID goodsId, Location warehouse, BigDecimal amount) {
    if (warehouse.getLocationType() != LocationType.WAREHOUSE
        || warehouse.getStatus() != LocationStatus.ACTIVE) return;
    String key = balanceKey(goodsId, warehouse.getId());
    totals.computeIfPresent(key, (ignored, current) -> current.add(amount));
  }

  private String balanceKey(UUID goodsId, UUID locationId) {
    return goodsId + ":" + locationId;
  }

  private TransportOrderResponse orderResponse(TransportOrder order) {
    ScheduleGoods assignment = scheduleGoods.findByTransportOrder_Id(order.getId()).orElse(null);
    return new TransportOrderResponse(
        order.getId(), order.getGoods().getId(), order.getGoods().getName(), order.getQuantity(),
        order.getOriginLocation().getId(), order.getOriginLocation().getLocationName(),
        order.getOriginLocation().getProvince(), order.getDestinationLocation().getId(),
        order.getDestinationLocation().getLocationName(), order.getDestinationLocation().getProvince(),
        order.getDirection(), assignment == null ? null : assignment.getId(),
        assignment == null ? null : assignment.getSchedule().getId(),
        assignment == null ? null : assignment.getStatus());
  }

  private ScheduleGoodsResponse assignmentResponse(ScheduleGoods assignment) {
    return new ScheduleGoodsResponse(
        assignment.getId(), assignment.getSchedule().getId(), assignment.getTransportOrder().getId(),
        assignment.getCreatedAt(), assignment.getStatus());
  }

  private InventoryEventResponse eventResponse(InventoryEvent event) {
    Location origin = event.getOriginLocation();
    Location destination = event.getDestinationLocation();
    return new InventoryEventResponse(
        event.getId(), event.getTransportOrder().getId(), event.getTransportOrder().getGoods().getName(),
        event.getTransactionType(), origin == null ? null : origin.getId(),
        origin == null ? null : origin.getLocationName(), destination == null ? null : destination.getId(),
        destination == null ? null : destination.getLocationName(), event.getCreatedAt());
  }
}
