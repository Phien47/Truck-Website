package org.example.homework_truckweb.api;

import jakarta.validation.Valid;
import java.util.*;
import org.example.homework_truckweb.api.dto.*;
import org.example.homework_truckweb.domain.ApprovalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.example.homework_truckweb.service.InventoryExcelService;
import org.example.homework_truckweb.service.OperationsService;
import org.example.homework_truckweb.service.TransportOrderService;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class OperationsController {
  final OperationsService s;
  final InventoryExcelService excel;
  final TransportOrderService transportOrders;

  public OperationsController(
      OperationsService s, InventoryExcelService excel, TransportOrderService transportOrders) {
    this.s = s;
    this.excel = excel;
    this.transportOrders = transportOrders;
  }

  @GetMapping("/api/routes")
  @PreAuthorize("hasAuthority('ROUTE_READ')")
  Page<RouteResponse> routes(Pageable pageable) {
    return s.routes(pageable);
  }

  @PostMapping("/api/routes")
  @PreAuthorize("hasAuthority('ROUTE_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  RouteResponse route(@Valid @RequestBody RouteRequest r) {
    return s.routeCreate(r);
  }

  @PutMapping("/api/routes/{id}")
  @PreAuthorize("hasAuthority('ROUTE_WRITE')")
  RouteResponse routeUpdate(@PathVariable UUID id, @Valid @RequestBody RouteRequest r) {
    return s.routeUpdate(id, r);
  }

  @DeleteMapping("/api/routes/{id}")
  @PreAuthorize("hasAuthority('ROUTE_WRITE')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void routeDelete(@PathVariable UUID id) {
    s.routeDelete(id);
  }

  @GetMapping("/api/schedules")
  @PreAuthorize("hasAuthority('SCHEDULE_READ')")
  Page<ScheduleResponse> schedules(Pageable pageable) {
    return s.schedules(pageable);
  }

  @PostMapping("/api/schedules")
  @PreAuthorize("hasAuthority('SCHEDULE_CREATE')")
  @ResponseStatus(HttpStatus.CREATED)
  ScheduleResponse schedule(@Valid @RequestBody ScheduleRequest r, Authentication a) {
    return s.scheduleCreate(r, a.getName());
  }

  @PatchMapping("/api/schedules/{id}/salary")
  @PreAuthorize("hasAuthority('SCHEDULE_SALARY_WRITE')")
  ScheduleResponse scheduleSalary(
      @PathVariable UUID id, @Valid @RequestBody ScheduleSalaryUpdateRequest request, Authentication a) {
    return s.updateScheduleSalary(id, request.scheduleSalary(), a.getName());
  }

  @PostMapping("/api/schedules/{id}/start-journey")
  @PreAuthorize("hasAuthority('SCHEDULE_START')")
  ScheduleResponse startJourney(@PathVariable UUID id, Authentication a) {
    return s.startJourney(id, a.getName());
  }

  @PostMapping("/api/schedules/{scheduleId}/transport-orders/{orderId}/inventory-events")
  @PreAuthorize("hasAuthority('SCHEDULE_START')")
  InventoryEventResponse recordJourneyEvent(
      @PathVariable UUID scheduleId,
      @PathVariable UUID orderId,
      @Valid @RequestBody JourneyInventoryEventRequest request,
      Authentication a) {
    return s.recordJourneyEvent(scheduleId, orderId, request.transactionType(), a.getName());
  }

  @PostMapping("/api/schedules/{id}/end-journey")
  @PreAuthorize("hasAuthority('SCHEDULE_END')")
  ScheduleResponse endJourney(@PathVariable UUID id, Authentication a) {
    return s.endJourney(id, a.getName());
  }

  @GetMapping("/api/schedules/me")
  @PreAuthorize("hasAuthority('SCHEDULE_READ_OWN')")
  Page<ScheduleResponse> mySchedules(
      @RequestParam(required = false) UUID userId, Authentication a, Pageable pageable) {
    return s.schedulesForUser(userId, a.getName(), pageable);
  }

  @PostMapping("/api/schedules/{id}/submit")
  @PreAuthorize("hasAuthority('SCHEDULE_SUBMIT')")
  ScheduleResponse submitSchedule(@PathVariable UUID id, Authentication a) {
    return s.submitSchedule(id, a.getName());
  }

  @DeleteMapping("/api/schedules/{id}/unsubmit")
  @PreAuthorize("hasAuthority('SCHEDULE_CREATE')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void unsubmitSchedule(@PathVariable UUID id, Authentication a) {
    s.unsubmitSchedule(id, a.getName());
  }

  @PatchMapping("/api/schedules/{id}/status")
  @PreAuthorize("hasAuthority('SCHEDULE_APPROVE')")
  ScheduleResponse scheduleStatus(
      @PathVariable UUID id, @RequestParam ApprovalStatus status, Authentication a) {
    return s.scheduleStatus(id, status, a.getName());
  }

  @GetMapping("/api/expenses")
  @PreAuthorize("hasAuthority('EXPENSE_READ')")
  Page<ExpenseResponse> expenses(Pageable pageable) {
    return s.expenses(pageable);
  }

  @PostMapping("/api/expenses")
  @PreAuthorize("hasAuthority('EXPENSE_CREATE')")
  @ResponseStatus(HttpStatus.CREATED)
  ExpenseResponse createExpense(@Valid @RequestBody ExpenseRequest r, Authentication a) {
    return s.createExpense(r, a.getName());
  }

  @GetMapping("/api/expenses/me")
  @PreAuthorize("hasAuthority('EXPENSE_READ_OWN')")
  Page<ExpenseResponse> myExpenses(Authentication a, Pageable pageable) {
    return s.myExpenses(a.getName(), pageable);
  }

  @PostMapping("/api/expenses/{id}/submit")
  @PreAuthorize("hasAuthority('EXPENSE_SUBMIT')")
  ExpenseResponse submitExpense(@PathVariable UUID id, Authentication a) {
    return s.submitExpense(id, a.getName());
  }

  @DeleteMapping("/api/expenses/{id}/unsubmit")
  @PreAuthorize("hasAuthority('EXPENSE_CREATE')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void unsubmitExpense(@PathVariable UUID id, Authentication a) {
    s.unsubmitExpense(id, a.getName());
  }

  @PatchMapping("/api/expenses/{id}/status")
  @PreAuthorize("hasAuthority('EXPENSE_APPROVE')")
  ExpenseResponse expenseStatus(
      @PathVariable UUID id, @RequestParam ApprovalStatus status, Authentication a) {
    return s.expenseStatus(id, status, a.getName());
  }

  @GetMapping("/api/inventory/transactions")
  @PreAuthorize("hasAuthority('INVENTORY_READ')")
  Page<InventoryResponse> inventory(
      @RequestParam(required = false) String search, Pageable pageable) {
    return s.inventory(search, pageable);
  }

  @GetMapping("/api/inventory/balances")
  @PreAuthorize("hasAuthority('INVENTORY_READ')")
  Page<InventoryBalanceResponse> balances(Pageable pageable) {
    return s.balances(pageable);
  }

  @GetMapping("/api/inventory/warehouse-balances")
  @PreAuthorize("hasAuthority('INVENTORY_READ')")
  Page<WarehouseInventoryBalanceResponse> warehouseBalances(Pageable pageable) {
    return transportOrders.balances(pageable);
  }

  @GetMapping("/api/transport-orders")
  @PreAuthorize("hasAuthority('INVENTORY_READ')")
  Page<TransportOrderResponse> transportOrders(Pageable pageable) {
    return transportOrders.orders(pageable);
  }

  @PostMapping("/api/transport-orders")
  @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  TransportOrderResponse createTransportOrder(@Valid @RequestBody TransportOrderRequest request) {
    return transportOrders.createOrder(request);
  }

  @GetMapping("/api/schedule-goods")
  @PreAuthorize("hasAuthority('INVENTORY_READ')")
  Page<ScheduleGoodsResponse> scheduleGoods(Pageable pageable) {
    return transportOrders.assignments(pageable);
  }

  @PostMapping("/api/schedule-goods")
  @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  ScheduleGoodsResponse assignTransportOrder(@Valid @RequestBody ScheduleGoodsRequest request) {
    return transportOrders.assign(request);
  }

  @PatchMapping("/api/schedule-goods/{id}/status")
  @PreAuthorize("hasAuthority('INVENTORY_EVENT_WRITE')")
  ScheduleGoodsResponse scheduleGoodsStatus(
      @PathVariable UUID id, @Valid @RequestBody ScheduleGoodsStatusRequest request) {
    return transportOrders.updateAssignmentStatus(id, request.status());
  }

  @GetMapping("/api/inventory/events")
  @PreAuthorize("hasAuthority('INVENTORY_READ')")
  Page<InventoryEventResponse> inventoryEvents(Pageable pageable) {
    return transportOrders.events(pageable);
  }

  @GetMapping("/api/transport-orders/{id}/inventory-events")
  @PreAuthorize("hasAuthority('INVENTORY_READ')")
  List<InventoryEventResponse> transportOrderEvents(@PathVariable UUID id) {
    return transportOrders.eventsForOrder(id);
  }

  @PostMapping("/api/transport-orders/{id}/inventory-events")
  @PreAuthorize("hasAuthority('INVENTORY_EVENT_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  InventoryEventResponse createInventoryEvent(
      @PathVariable UUID id, @Valid @RequestBody InventoryEventRequest request) {
    return transportOrders.createEvent(id, request);
  }

  @PostMapping("/api/inventory/transactions")
  @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  InventoryResponse inventory(@Valid @RequestBody InventoryRequest r, Authentication a) {
    return s.inventoryCreate(r, a.getName());
  }

  @GetMapping("/api/inventory/goods")
  @PreAuthorize("hasAuthority('INVENTORY_READ')")
  List<GoodsResponse> inventoryGoods() {
    return s.inventoryGoods();
  }

  @PostMapping("/api/inventory/goods")
  @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  GoodsResponse createInventoryGoods(@Valid @RequestBody GoodsRequest request) {
    return s.createInventoryGoods(request);
  }

  @PutMapping("/api/inventory/goods/{id}")
  @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
  GoodsResponse updateInventoryGoods(@PathVariable UUID id, @Valid @RequestBody GoodsRequest request) {
    return s.updateInventoryGoods(id, request);
  }

  @DeleteMapping("/api/inventory/goods/{id}")
  @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void deleteInventoryGoods(@PathVariable UUID id) {
    s.deleteInventoryGoods(id);
  }

  @PatchMapping("/api/inventory/transactions/{id}/schedule")
  @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
  InventoryResponse assignInventorySchedule(
      @PathVariable UUID id, @RequestBody InventoryScheduleRequest request) {
    return s.assignInventorySchedule(id, request.scheduleId());
  }

  @PostMapping(value = "/api/inventory/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
  public Map<String, Integer> importInventory(
      @RequestPart("file") MultipartFile file, Authentication authentication) {
    return Map.of("imported", excel.importWorkbook(file, authentication.getName()));
  }

  @GetMapping(
      value = "/api/inventory/export",
      produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
  @PreAuthorize("hasAuthority('INVENTORY_EXPORT')")
  public ResponseEntity<byte[]> exportInventory(@RequestParam(required = false) String search) {
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventory.xlsx")
        .body(excel.exportWorkbook(search));
  }
}
