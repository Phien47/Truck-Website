package org.example.homework_truckweb.service;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.example.homework_truckweb.api.dto.*;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.*;
import org.example.homework_truckweb.mapper.*;
import org.example.homework_truckweb.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OperationsService {
  private static final Logger log = LoggerFactory.getLogger(OperationsService.class);
  final RouteTemplateRepository routes;
  final ScheduleRepository schedules;
  final ExpenseRepository expenses;
  final InventoryTransactionRepository inventory;
  final TruckRepository trucks;
  final UserRepository users;
  private final LocationRepository locations;
  private final GoodsRepository goodsCatalog;
  private final QueryDslReadRepository readRepository;
  private final ScheduleExpenseTypeRepository expenseTypes;
  private final RouteMapper routeMapper;
  private final ScheduleMapper scheduleMapper;
  private final ExpenseMapper expenseMapper;
  private final InventoryMapper inventoryMapper;
  private final ScheduleGoodsRepository scheduleGoods;
  private final TransportOrderService transportOrders;

  @Autowired
  public OperationsService(
      RouteTemplateRepository a,
      ScheduleRepository b,
      ExpenseRepository c,
      InventoryTransactionRepository d,
      TruckRepository e,
      UserRepository f,
      QueryDslReadRepository readRepository,
      ScheduleExpenseTypeRepository expenseTypes,
      RouteMapper routeMapper,
      ScheduleMapper scheduleMapper,
      ExpenseMapper expenseMapper,
      InventoryMapper inventoryMapper,
      LocationRepository locations,
      GoodsRepository goodsCatalog,
      ScheduleGoodsRepository scheduleGoods,
      TransportOrderService transportOrders) {
    routes = a;
    schedules = b;
    expenses = c;
    inventory = d;
    trucks = e;
    users = f;
    this.readRepository = readRepository;
    this.expenseTypes = expenseTypes;
    this.routeMapper = routeMapper;
    this.scheduleMapper = scheduleMapper;
    this.expenseMapper = expenseMapper;
    this.inventoryMapper = inventoryMapper;
    this.locations = locations;
    this.goodsCatalog = goodsCatalog;
    this.scheduleGoods = scheduleGoods;
    this.transportOrders = transportOrders;
  }

  public OperationsService(
      RouteTemplateRepository a,
      ScheduleRepository b,
      ExpenseRepository c,
      InventoryTransactionRepository d,
      TruckRepository e,
      UserRepository f,
      QueryDslReadRepository readRepository,
      ScheduleExpenseTypeRepository expenseTypes,
      RouteMapper routeMapper,
      ScheduleMapper scheduleMapper,
      ExpenseMapper expenseMapper,
      InventoryMapper inventoryMapper,
      LocationRepository locations,
      GoodsRepository goodsCatalog,
      ScheduleGoodsRepository scheduleGoods) {
    this(
        a, b, c, d, e, f, readRepository, expenseTypes, routeMapper, scheduleMapper,
        expenseMapper, inventoryMapper, locations, goodsCatalog, scheduleGoods, null);
  }

  public OperationsService(
      RouteTemplateRepository a,
      ScheduleRepository b,
      ExpenseRepository c,
      InventoryTransactionRepository d,
      TruckRepository e,
      UserRepository f,
      QueryDslReadRepository readRepository,
      ScheduleExpenseTypeRepository expenseTypes,
      RouteMapper routeMapper,
      ScheduleMapper scheduleMapper,
      ExpenseMapper expenseMapper,
      InventoryMapper inventoryMapper,
      LocationRepository locations,
      GoodsRepository goodsCatalog) {
    this(
        a, b, c, d, e, f, readRepository, expenseTypes, routeMapper, scheduleMapper,
        expenseMapper, inventoryMapper, locations, goodsCatalog, null);
  }

  public OperationsService(
      RouteTemplateRepository a,
      ScheduleRepository b,
      ExpenseRepository c,
      InventoryTransactionRepository d,
      TruckRepository e,
      UserRepository f,
      QueryDslReadRepository readRepository,
      ScheduleExpenseTypeRepository expenseTypes,
      RouteMapper routeMapper,
      ScheduleMapper scheduleMapper,
      ExpenseMapper expenseMapper,
      InventoryMapper inventoryMapper) {
    this(
        a, b, c, d, e, f, readRepository, expenseTypes, routeMapper, scheduleMapper,
        expenseMapper, inventoryMapper, null, null, null);
  }

  public Page<RouteResponse> routes(Pageable pageable) {
    return readRepository.routes(pageable).map(routeMapper::toResponse);
  }

  public RouteResponse routeCreate(RouteRequest r) {
    Location origin = activeLocation(r.originLocationId());
    Location destination = activeLocation(r.destinationLocationId());
    String name = origin.getProvince() + " - " + destination.getProvince();
    if (routes.existsByNameIgnoreCase(name)) {
      throw new AppException(ErrorCode.BAD_REQUEST, "A route with this name already exists");
    }
    return routeMapper.toResponse(routes.save(routeMapper.toEntity(r, origin, destination)));
  }

  public RouteResponse routeUpdate(UUID id, RouteRequest r) {
    RouteTemplate x = route(id);
    Location origin = activeLocation(r.originLocationId());
    Location destination = activeLocation(r.destinationLocationId());
    String name = origin.getProvince() + " - " + destination.getProvince();
    if (routes.existsByNameIgnoreCaseAndIdNot(name, id)) {
      throw new AppException(ErrorCode.BAD_REQUEST, "A route with this name already exists");
    }
    routeMapper.updateEntity(r, x, origin, destination);
    return routeMapper.toResponse(x);
  }

  public void routeDelete(UUID id) {
    routes.delete(route(id));
  }

  public Page<ScheduleResponse> schedules(Pageable pageable) {
    return readRepository.schedules(pageable).map(scheduleMapper::toResponse);
  }

  public Page<ScheduleResponse> schedulesForUser(
      UUID requestedUserId, String username, Pageable pageable) {
    AppUser actor = user(username);
    UUID driverId = requestedUserId == null ? actor.getId() : requestedUserId;
    if (!driverId.equals(actor.getId()) && !canViewOtherUsers(actor)) {
      throw new AppException(ErrorCode.FORBIDDEN, "You can view only your own schedules");
    }
    if (!users.existsById(driverId)) {
      throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + driverId);
    }
    return readRepository.schedulesByDriver(driverId, pageable).map(scheduleMapper::toResponse);
  }

  public ScheduleResponse scheduleCreate(ScheduleRequest r, String username) {
    AppUser actor = user(username);
    if (actor.getRole() != Role.MANAGER && actor.getRole() != Role.ADMIN) {
      throw new AppException(
          ErrorCode.FORBIDDEN, "Only managers and admins can create schedules");
    }
    if (r.documentUrls() != null && !r.documentUrls().isBlank()) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Upload schedule documents after creating the schedule");
    }
    if (actor.getRole() != Role.MANAGER
        && r.scheduleSalary() != null
        && r.scheduleSalary().compareTo(BigDecimal.ZERO) != 0) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only managers can set schedule salary");
    }
    if (r.driverId() == null) {
      throw new AppException(ErrorCode.BAD_REQUEST, "A driver is required to create a schedule");
    }
    AppUser driver =
        users
            .findById(r.driverId())
            .orElseThrow(
                () ->
                    new AppException(
                        ErrorCode.RESOURCE_NOT_FOUND, "Driver not found: " + r.driverId()));
    if (driver.getRole() != Role.DRIVER) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Schedules must be assigned to a driver");
    }
    if (!driver.isEnabled() || !driver.isOnline()) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The selected driver is not available");
    }
    Truck assignedTruck = truck(r.truckId());
    if (assignedTruck.getDriver() == null
        || !assignedTruck.getDriver().getId().equals(driver.getId())) {
      throw new AppException(
          ErrorCode.FORBIDDEN, "The selected truck is not assigned to the selected driver");
    }
    ScheduleRequest scheduleRequest =
        new ScheduleRequest(
            r.routeId(),
            r.truckId(),
            r.driverId(),
            r.scheduledAt() == null ? LocalDateTime.now() : r.scheduledAt(),
            actor.getRole() == Role.MANAGER ? r.scheduleSalary() : null,
            r.documentUrls());
    Schedule created =
        scheduleMapper.toEntity(
            scheduleRequest,
            r.routeId() == null ? null : route(r.routeId()),
            assignedTruck,
            driver);
    transition(created, ApprovalStatus.PENDING);
    Schedule saved = schedules.save(created);
    log.info(
        "Schedule created. scheduleId={} driver={} createdBy={}",
        saved.getId(),
        saved.getDriver().getUsername(),
        actor.getUsername());
    return scheduleMapper.toResponse(saved);
  }

  public ScheduleResponse updateScheduleSalary(UUID id, BigDecimal salary, String username) {
    AppUser actor = user(username);
    if (!actor.getRole().hasPermission(Permission.SCHEDULE_SALARY_WRITE)) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only managers and admins can update schedule salary");
    }
    if (salary == null || salary.compareTo(BigDecimal.ZERO) < 0) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Schedule salary must be zero or greater");
    }
    Schedule schedule = schedule(id);
    if (schedule.getStatus() != ApprovalStatus.DRAFT
        && schedule.getStatus() != ApprovalStatus.PENDING) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Schedule salary can only be changed before approval");
    }
    schedule.setScheduleSalary(salary);
    return scheduleMapper.toResponse(schedule);
  }

  public ScheduleResponse startJourney(UUID id, String username) {
    AppUser actor = user(username);
    Schedule schedule = schedule(id);
    if (!schedule.getDriver().getId().equals(actor.getId())) {
      throw new AppException(ErrorCode.FORBIDDEN, "You can start only your own journeys");
    }
    if (schedule.getStatus() != ApprovalStatus.APPROVED) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only approved schedules can be started");
    }
    if (schedule.getStartAt() != null) {
      throw new AppException(ErrorCode.BAD_REQUEST, "This journey has already been started");
    }
    if (schedules.existsByDriverIdAndStartAtIsNotNullAndEndAtIsNull(actor.getId())) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "You must end your current journey before starting another");
    }

    Truck truck = schedule.getTruck();
    if (truck.getDriver() == null || !truck.getDriver().getId().equals(actor.getId())) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "The schedule truck is no longer assigned to you");
    }
    if (truck.getStatus() != TruckStatus.AVAILABLE) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The truck is not available");
    }

    schedule.setStartAt(LocalDateTime.now());
    truck.setStatus(TruckStatus.IN_USE);
    log.info("Journey started. scheduleId={} driver={}", id, username);
    return scheduleMapper.toResponse(schedule);
  }

  public InventoryEventResponse recordJourneyEvent(
      UUID scheduleId, UUID orderId, InventoryTransactionType transactionType, String username) {
    AppUser actor = user(username);
    Schedule schedule = schedule(scheduleId);
    if (!schedule.getDriver().getId().equals(actor.getId())) {
      throw new AppException(ErrorCode.FORBIDDEN, "You can record transactions only for your own journey");
    }
    if (schedule.getStartAt() == null || schedule.getEndAt() != null) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The journey is not in progress");
    }
    if (transportOrders == null) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Journey inventory transactions are unavailable");
    }
    return transportOrders.recordScheduleEvent(scheduleId, orderId, transactionType);
  }

  public ScheduleResponse endJourney(UUID id, String username) {
    AppUser actor = user(username);
    Schedule schedule = schedule(id);
    if (!schedule.getDriver().getId().equals(actor.getId())) {
      throw new AppException(ErrorCode.FORBIDDEN, "You can end only your own journeys");
    }
    if (schedule.getStartAt() == null || schedule.getEndAt() != null) {
      throw new AppException(ErrorCode.BAD_REQUEST, "This journey is not in progress");
    }

    Truck truck = schedule.getTruck();
    if (truck.getStatus() != TruckStatus.IN_USE) {
      throw new AppException(ErrorCode.BAD_REQUEST, "The schedule truck is not in use");
    }

    if (transportOrders != null) {
      transportOrders.ensureScheduleEventsComplete(id);
    }
    schedule.setEndAt(LocalDateTime.now());
    truck.setStatus(TruckStatus.AVAILABLE);
    log.info("Journey ended. scheduleId={} driver={}", id, username);
    return scheduleMapper.toResponse(schedule);
  }

  public ScheduleResponse scheduleStatus(UUID id, ApprovalStatus s, String username) {
    Schedule x = schedule(id);
    if (s != ApprovalStatus.APPROVED && s != ApprovalStatus.REJECTED) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Schedules can only be approved or rejected here");
    }
    if (x.getStatus() != ApprovalStatus.PENDING) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Only pending schedules can be approved or rejected");
    }
    if (x.getDriver().getUsername().equals(username)) {
      throw new AppException(ErrorCode.FORBIDDEN, "You cannot approve or reject your own schedule");
    }
    boolean hasSalary =
        x.getScheduleSalary() != null && x.getScheduleSalary().compareTo(BigDecimal.ZERO) > 0;
    if (s == ApprovalStatus.APPROVED && !hasSalary) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "A schedule cannot be approved without salary greater than zero");
    }
    transition(x, s);
    log.info("Schedule status updated. scheduleId={} status={}", x.getId(), s);
    return scheduleMapper.toResponse(x);
  }

  public ScheduleResponse submitSchedule(UUID id, String username) {
    Schedule x = schedule(id);
    if (!x.getDriver().getUsername().equals(username)) {
      throw new AppException(ErrorCode.FORBIDDEN, "You can submit only your own schedules");
    }
    if (x.getStatus() != ApprovalStatus.DRAFT) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only draft schedules can be submitted");
    }
    transition(x, ApprovalStatus.PENDING);
    log.info("Schedule submitted for approval. scheduleId={} driver={}", x.getId(), username);
    return scheduleMapper.toResponse(x);
  }

  public void unsubmitSchedule(UUID id, String username) {
    Schedule x = schedule(id);
    if (!x.getDriver().getUsername().equals(username)) {
      throw new AppException(ErrorCode.FORBIDDEN, "You can delete only your own schedules");
    }
    if (x.getStatus() != ApprovalStatus.DRAFT) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only draft schedules can be deleted");
    }
    if (expenses.existsByScheduleId(id)) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Schedules with linked expenses cannot be deleted");
    }
    schedules.delete(x);
    log.info("Schedule draft deleted. scheduleId={} driver={}", id, username);
  }

  public String attachDocument(UUID id, String username, String documentUrl) {
    Schedule schedule = scheduleForDocumentUpload(id, username);
    String previous = schedule.getDocumentUrls();
    schedule.setDocumentUrls(
        previous == null || previous.isBlank() ? documentUrl : previous + "," + documentUrl);
    log.info("Schedule document attached. scheduleId={} driver={}", id, username);
    return documentUrl;
  }

  public String replaceDocument(UUID id, String username, String documentUrl) {
    Schedule schedule = scheduleForDocumentUpload(id, username);
    schedule.setDocumentUrls(documentUrl);
    log.info("Schedule document replaced. scheduleId={} driver={}", id, username);
    return documentUrl;
  }

  public void assertCanUploadDocument(UUID id, String username) {
    scheduleForDocumentUpload(id, username);
  }

  private Schedule scheduleForDocumentUpload(UUID id, String username) {
    AppUser actor = user(username);
    if (!actor.getRole().hasPermission(Permission.DOCUMENT_UPLOAD)) {
      throw new AppException(
          ErrorCode.FORBIDDEN, "You cannot upload documents to schedules");
    }
    return schedule(id);
  }

  public void assertCanAccessDocument(String filename, String username) {
    AppUser actor = user(username);
    boolean staff = actor.getRole().hasPermission(Permission.DOCUMENT_READ_ALL);
    String documentUrl = "/api/documents/" + filename;
    boolean allowed =
        schedules.findAll().stream()
            .filter(x -> x.getDocumentUrls() != null)
            .filter(
                x ->
                    Arrays.stream(x.getDocumentUrls().split(","))
                        .map(String::trim)
                        .anyMatch(documentUrl::equals))
            .anyMatch(x -> staff || x.getDriver().getId().equals(actor.getId()));
    if (!allowed) {
      throw new AppException(ErrorCode.FORBIDDEN, "You cannot access this schedule document");
    }
  }

  public Page<ExpenseResponse> expenses(Pageable pageable) {
    return readRepository.expenses(pageable).map(expenseMapper::toResponse);
  }

  public Page<ExpenseResponse> myExpenses(String username, Pageable pageable) {
    AppUser user = user(username);
    return readRepository
        .expensesByRequester(user.getId(), pageable)
        .map(expenseMapper::toResponse);
  }

  public ExpenseResponse createExpense(ExpenseRequest r, String username) {
    AppUser actor = user(username);
    if (!actor.getRole().hasPermission(Permission.EXPENSE_CREATE)) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only drivers can create expenses");
    }

    Truck assignedTruck = truck(r.truckId());
    if (assignedTruck.getDriver() == null
        || !actor.getId().equals(assignedTruck.getDriver().getId())) {
      throw new AppException(ErrorCode.FORBIDDEN, "Drivers can create expenses only for their assigned truck");
    }

    Schedule schedule = r.scheduleId() == null ? null : schedule(r.scheduleId());
    if (schedule != null
        && (schedule.getDriver() == null
            || !actor.getId().equals(schedule.getDriver().getId())
            || schedule.getTruck() == null
            || !assignedTruck.getId().equals(schedule.getTruck().getId()))) {
      throw new AppException(ErrorCode.FORBIDDEN, "Drivers can link expenses only to their own schedule");
    }
    if (schedule != null && (schedule.getStartAt() == null || schedule.getEndAt() != null)) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Expenses can only be created during a journey");
    }

    Expense saved =
        expenses.save(
            expenseMapper.toEntity(
                r,
                assignedTruck,
                schedule,
                actor,
                expenseType(r.typeId())));
    log.info(
        "Expense created as draft. expenseId={} requester={} truckId={}",
        saved.getId(),
        username,
        saved.getTruck().getId());
    return expenseMapper.toResponse(saved);
  }

  public ExpenseResponse submitExpense(UUID id, String username) {
    AppUser actor = user(username);
    if (!actor.getRole().hasPermission(Permission.EXPENSE_SUBMIT)) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only accountants can submit expenses");
    }
    Expense x = expense(id);
    if (x.getStatus() != ApprovalStatus.DRAFT) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only draft expenses can be submitted");
    }
    transition(x, ApprovalStatus.PENDING);
    log.info("Expense submitted for approval. expenseId={} accountant={}", x.getId(), username);
    return expenseMapper.toResponse(x);
  }

  public void unsubmitExpense(UUID id, String username) {
    Expense x = expense(id);
    if (!x.getRequester().getUsername().equals(username)) {
      throw new AppException(ErrorCode.FORBIDDEN, "You can delete only your own expenses");
    }
    if (x.getStatus() != ApprovalStatus.DRAFT) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only draft expenses can be deleted");
    }
    expenses.delete(x);
    log.info("Expense draft deleted. expenseId={} requester={}", id, username);
  }

  public ExpenseResponse expenseStatus(UUID id, ApprovalStatus s, String username) {
    AppUser actor = user(username);
    if (!actor.getRole().hasPermission(Permission.EXPENSE_APPROVE)) {
      throw new AppException(ErrorCode.FORBIDDEN, "Only managers can approve or reject expenses");
    }
    Expense x = expense(id);
    if (s != ApprovalStatus.APPROVED && s != ApprovalStatus.REJECTED) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Expenses can only be approved or rejected here");
    }
    if (x.getStatus() != ApprovalStatus.PENDING) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Only pending expenses can be approved or rejected");
    }
    if (x.getRequester().getUsername().equals(username)) {
      throw new AppException(ErrorCode.FORBIDDEN, "You cannot approve or reject your own expense");
    }
    transition(x, s);
    log.info("Expense status updated. expenseId={} status={}", x.getId(), s);
    return expenseMapper.toResponse(x);
  }

  public Page<InventoryResponse> inventory(String search, Pageable pageable) {
    return readRepository.inventory(search, pageable).map(inventoryMapper::toResponse);
  }

  public InventoryResponse inventoryCreate(InventoryRequest r, String username) {
    Goods goods =
        goodsCatalog
            .findById(r.goodsId())
            .orElseThrow(
                () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Goods not found: " + r.goodsId()));
    InventoryTransaction transaction = inventoryMapper.toEntity(r, goods, user(username));
    if (r.scheduleId() != null) {
      applyInventorySchedule(transaction, r.scheduleId());
    }
    return inventoryMapper.toResponse(inventory.save(transaction));
  }

  public List<GoodsResponse> inventoryGoods() {
    return goodsCatalog.findAll(org.springframework.data.domain.Sort.by("name")).stream()
        .map(this::goodsResponse)
        .toList();
  }

  public GoodsResponse createInventoryGoods(GoodsRequest request) {
    String name = request.name().trim();
    String goodCode = request.goodCode().trim();
    if (goodsCatalog.findByNameIgnoreCase(name).isPresent()) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Goods with this name already exists");
    }
    if (goodsCatalog.findByGoodCodeIgnoreCase(goodCode).isPresent()) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Goods with this code already exists");
    }
    Goods goods = new Goods();
    goods.setName(name);
    goods.setGoodCode(goodCode);
    goods.setDescription(normalizeDescription(request.description()));
    return goodsResponse(goodsCatalog.save(goods));
  }

  public GoodsResponse updateInventoryGoods(UUID id, GoodsRequest request) {
    Goods goods =
        goodsCatalog.findById(id)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Goods not found: " + id));
    String name = request.name().trim();
    String goodCode = request.goodCode().trim();
    if (goodsCatalog.findByNameIgnoreCase(name).filter(existing -> !existing.getId().equals(id)).isPresent()) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Goods with this name already exists");
    }
    if (goodsCatalog.findByGoodCodeIgnoreCase(goodCode).filter(existing -> !existing.getId().equals(id)).isPresent()) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Goods with this code already exists");
    }
    goods.setName(name);
    goods.setGoodCode(goodCode);
    goods.setDescription(normalizeDescription(request.description()));
    return goodsResponse(goodsCatalog.save(goods));
  }

  public void deleteInventoryGoods(UUID id) {
    Goods goods =
        goodsCatalog.findById(id)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Goods not found: " + id));
    if (inventory.existsByGoods_Id(id)) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Goods linked to inventory transactions cannot be deleted");
    }
    goodsCatalog.delete(goods);
  }

  private GoodsResponse goodsResponse(Goods goods) {
    return new GoodsResponse(goods.getId(), goods.getName(), goods.getGoodCode(), goods.getDescription());
  }

  private String normalizeDescription(String description) {
    if (description == null) return null;
    String normalized = description.trim();
    return normalized.isEmpty() ? null : normalized;
  }

  public InventoryResponse assignInventorySchedule(UUID transactionId, UUID scheduleId) {
    InventoryTransaction transaction =
        inventory
            .findById(transactionId)
            .orElseThrow(
                () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Inventory transaction not found: " + transactionId));
    applyInventorySchedule(transaction, scheduleId);
    return inventoryMapper.toResponse(inventory.save(transaction));
  }

  private void applyInventorySchedule(InventoryTransaction transaction, UUID scheduleId) {
    if (scheduleId == null) {
      transaction.setSchedule(null);
      transaction.setOriginLocation(null);
      transaction.setDestinationLocation(null);
      return;
    }

    Schedule linkedSchedule = schedule(scheduleId);
    if (linkedSchedule.getStatus() != ApprovalStatus.PENDING) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Inventory can only be assigned to a pending schedule");
    }
    Location origin = activeLocation(linkedSchedule.getRoute().getOriginLocation().getId());
    Location destination = activeLocation(linkedSchedule.getRoute().getDestinationLocation().getId());
    validateInventoryLocations(transaction.getDirection(), origin, destination);
    if (transaction.getSchedule() == null && transaction.getDirection() == InventoryDirection.OUTBOUND) {
      BigDecimal available = inventory.currentBalance(transaction.getGoods().getName());
      if (available.compareTo(transaction.getQuantity()) < 0) {
        throw new AppException(
            ErrorCode.NOT_ENOUGH_QUANTITY,
            "Not enough quantity for " + transaction.getGoods().getName() + ". Available: " + available);
      }
    }
    transaction.setSchedule(linkedSchedule);
    transaction.setOriginLocation(origin);
    transaction.setDestinationLocation(destination);
  }

  public Page<InventoryBalanceResponse> balances(Pageable pageable) {
    return readRepository.inventoryBalances(pageable);
  }

  private void transition(Schedule x, ApprovalStatus s) {
    x.setStatus(s);
    if (s == ApprovalStatus.PENDING) x.setSubmittedAt(LocalDateTime.now());
    if (s == ApprovalStatus.APPROVED) x.setApprovedAt(LocalDateTime.now());
  }

  private void transition(Expense x, ApprovalStatus s) {
    x.setStatus(s);
    if (s == ApprovalStatus.PENDING) x.setSubmittedAt(LocalDateTime.now());
    if (s == ApprovalStatus.APPROVED) x.setApprovedAt(LocalDateTime.now());
  }

  private AppUser user(String n) {
    return users
        .findByUsername(n)
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + n));
  }

  private boolean canViewOtherUsers(AppUser user) {
    return user.getRole().hasPermission(Permission.USER_READ);
  }

  private Truck truck(UUID id) {
    return trucks
        .findById(id)
        .orElseThrow(
            () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Truck not found: " + id));
  }

  private RouteTemplate route(UUID id) {
    return routes
        .findById(id)
        .orElseThrow(
            () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Route not found: " + id));
  }

  private Location activeLocation(UUID id) {
    Location location =
        locations
            .findById(id)
            .orElseThrow(
                () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Location not found: " + id));
    if (location.getStatus() != LocationStatus.ACTIVE) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Inactive locations cannot be selected");
    }
    return location;
  }

  private void validateInventoryLocations(
      InventoryDirection direction, Location origin, Location destination) {
    boolean valid =
        switch (direction) {
          case INBOUND ->
              origin.getLocationType() == LocationType.SUPPLIER
                  && destination.getLocationType() == LocationType.WAREHOUSE;
          case OUTBOUND ->
              origin.getLocationType() == LocationType.SUPPLIER
                  && destination.getLocationType() == LocationType.CUSTOMER;
          case TRANSFER ->
              origin.getLocationType() == LocationType.WAREHOUSE
                  && destination.getLocationType() == LocationType.WAREHOUSE
                  && !origin.getId().equals(destination.getId());
        };
    if (!valid) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "The selected locations do not match the inventory direction");
    }
  }

  private Schedule schedule(UUID id) {
    return schedules
        .findById(id)
        .orElseThrow(
            () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Schedule not found: " + id));
  }

  private Expense expense(UUID id) {
    return expenses
        .findById(id)
        .orElseThrow(
            () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Expense not found: " + id));
  }

  private ScheduleExpenseType expenseType(UUID id) {
    return expenseTypes
        .findById(id)
        .orElseThrow(
            () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Expense type not found: " + id));
  }

}
