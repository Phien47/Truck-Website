package org.example.homework_truckweb.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.ApprovalStatus;
import org.example.homework_truckweb.domain.Expense;
import org.example.homework_truckweb.domain.Goods;
import org.example.homework_truckweb.domain.Location;
import org.example.homework_truckweb.domain.LocationStatus;
import org.example.homework_truckweb.domain.LocationType;
import org.example.homework_truckweb.domain.PayrollAdvance;
import org.example.homework_truckweb.domain.Role;
import org.example.homework_truckweb.domain.RouteTemplate;
import org.example.homework_truckweb.domain.Schedule;
import org.example.homework_truckweb.domain.ScheduleExpenseType;
import org.example.homework_truckweb.domain.Truck;
import org.example.homework_truckweb.domain.TruckStatus;
import org.example.homework_truckweb.repository.ExpenseRepository;
import org.example.homework_truckweb.repository.InventoryTransactionRepository;
import org.example.homework_truckweb.repository.GoodsRepository;
import org.example.homework_truckweb.repository.LocationRepository;
import org.example.homework_truckweb.repository.PayrollAdvanceRepository;
import org.example.homework_truckweb.repository.RouteTemplateRepository;
import org.example.homework_truckweb.repository.ScheduleExpenseTypeRepository;
import org.example.homework_truckweb.repository.ScheduleRepository;
import org.example.homework_truckweb.repository.TruckRepository;
import org.example.homework_truckweb.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class DatabaseSeeder {
  private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

  @Bean
  ApplicationRunner seedDatabase(
      Environment environment,
      UserRepository users,
      TruckRepository trucks,
      RouteTemplateRepository routes,
      ScheduleRepository schedules,
      ExpenseRepository expenses,
      InventoryTransactionRepository inventory,
      LocationRepository locations,
      GoodsRepository goodsCatalog,
      PayrollAdvanceRepository advances,
      ScheduleExpenseTypeRepository expenseTypes,
      PasswordEncoder passwordEncoder,
      TransactionTemplate transactionTemplate) {
    return arguments -> {
      if (!environment.getProperty("app.database.seed", Boolean.class, true)) {
        log.info("Database seed data is disabled.");
        return;
      }

      ensureReferenceSeeds(locations, goodsCatalog);
      if (!isOperationalDatabaseEmpty(
          users, trucks, routes, schedules, expenses, inventory, advances, expenseTypes)) {
        log.info("Database contains data; seed data is skipped.");
        return;
      }

      transactionTemplate.executeWithoutResult(
          status ->
              seed(
                  users,
                  trucks,
                  routes,
                  schedules,
                  expenses,
                  locations,
                  goodsCatalog,
                  advances,
                  expenseTypes,
                  passwordEncoder));
      log.info("Database is empty; default TruckWeb seed data was created.");
    };
  }

  private boolean isOperationalDatabaseEmpty(
      UserRepository users,
      TruckRepository trucks,
      RouteTemplateRepository routes,
      ScheduleRepository schedules,
      ExpenseRepository expenses,
      InventoryTransactionRepository inventory,
      PayrollAdvanceRepository advances,
      ScheduleExpenseTypeRepository expenseTypes) {
    return users.count() == 0
        && trucks.count() == 0
        && routes.count() == 0
        && schedules.count() == 0
        && expenses.count() == 0
        && inventory.count() == 0
        && advances.count() == 0
        && expenseTypes.count() == 0;
  }

  void seed(
      UserRepository users,
      TruckRepository trucks,
      RouteTemplateRepository routes,
      ScheduleRepository schedules,
      ExpenseRepository expenses,
      LocationRepository locations,
      GoodsRepository goodsCatalog,
      PayrollAdvanceRepository advances,
      ScheduleExpenseTypeRepository expenseTypes,
      PasswordEncoder passwordEncoder) {
    AppUser admin = createUser("admin", "System Administrator", Role.ADMIN, users, passwordEncoder);
    createUser("accountant", "Default Accountant", Role.ACCOUNTANT, users, passwordEncoder);
    createUser("manager", "Default Manager", Role.MANAGER, users, passwordEncoder);
    AppUser driverOne =
        createUser("driver01", "Nguyen Van An", Role.DRIVER, users, passwordEncoder);
    AppUser driverTwo =
        createUser("driver02", "Tran Thi Binh", Role.DRIVER, users, passwordEncoder);

    Location supplierA = requiredLocation(locations, "Supplier A");
    Location supplierB = requiredLocation(locations, "Supplier B");
    Location warehouseA = requiredLocation(locations, "Warehouse A");
    Location warehouseB = requiredLocation(locations, "Warehouse B");
    Location customerA = requiredLocation(locations, "Customer A");
    Truck truckOne = createTruck("51C-123.45", new BigDecimal("15.00"), driverOne, trucks);
    Truck truckTwo = createTruck("60C-678.90", new BigDecimal("10.00"), driverTwo, trucks);

    RouteTemplate routeOne = createRoute(supplierA, warehouseA, routes);
    RouteTemplate routeTwo = createRoute(supplierB, warehouseB, routes);

    ScheduleExpenseType fuel = createExpenseType("Fuel", expenseTypes);
    ScheduleExpenseType toll = createExpenseType("Toll", expenseTypes);
    createExpenseType("Maintenance", expenseTypes);
    createExpenseType("Repair", expenseTypes);
    createExpenseType("Vehicle offering", expenseTypes);

    LocalDateTime now = LocalDateTime.now();
    Schedule scheduleOne =
        createSchedule(
            routeOne, truckOne, driverOne, new BigDecimal("1500000.00"), now, schedules);
    Schedule scheduleTwo =
        createSchedule(
            routeTwo, truckTwo, driverTwo, new BigDecimal("1250000.00"), now.minusHours(2), schedules);
    createExpense(
        truckOne, scheduleOne, driverOne, fuel, new BigDecimal("850000.00"), now, expenses);
    createExpense(
        truckTwo, scheduleTwo, driverTwo, toll, new BigDecimal("120000.00"), now, expenses);
    createAdvance(driverOne, new BigDecimal("500000.00"), LocalDate.now(), advances);
    createAdvance(driverTwo, new BigDecimal("300000.00"), LocalDate.now(), advances);
    log.info(
        "Created default seed data for all tables. Initial admin username: {}",
        admin.getUsername());
  }

  private AppUser createUser(
      String username,
      String fullName,
      Role role,
      UserRepository users,
      PasswordEncoder passwordEncoder) {
    AppUser user = new AppUser();
    user.setUsername(username);
    user.setFullName(fullName);
    user.setRole(role);
    user.setPassword(passwordEncoder.encode("12345678"));
    user.setEnabled(true);
    return users.save(user);
  }

  private Truck createTruck(
      String licensePlate, BigDecimal capacity, AppUser driver, TruckRepository trucks) {
    Truck truck = new Truck();
    truck.setLicensePlate(licensePlate);
    truck.setCapacity(capacity);
    truck.setStatus(TruckStatus.AVAILABLE);
    truck.setDriver(driver);
    return trucks.save(truck);
  }

  private RouteTemplate createRoute(
      Location origin, Location destination, RouteTemplateRepository routes) {
    RouteTemplate route = new RouteTemplate();
    route.setName(origin.getProvince() + " - " + destination.getProvince());
    route.setOriginLocation(origin);
    route.setDestinationLocation(destination);
    route.setActive(true);
    return routes.save(route);
  }

  private ScheduleExpenseType createExpenseType(
      String name, ScheduleExpenseTypeRepository expenseTypes) {
    ScheduleExpenseType type = new ScheduleExpenseType();
    type.setName(name);
    type.setActive(true);
    return expenseTypes.save(type);
  }

  private Schedule createSchedule(
      RouteTemplate route,
      Truck truck,
      AppUser driver,
      BigDecimal salary,
      LocalDateTime scheduledAt,
      ScheduleRepository schedules) {
    Schedule schedule = new Schedule();
    schedule.setRoute(route);
    schedule.setTruck(truck);
    schedule.setDriver(driver);
    schedule.setScheduledAt(scheduledAt);
    schedule.setScheduleSalary(salary);
    schedule.setStatus(ApprovalStatus.APPROVED);
    schedule.setSubmittedAt(scheduledAt.minusHours(2));
    schedule.setApprovedAt(scheduledAt.minusHours(1));
    return schedules.save(schedule);
  }

  private void createExpense(
      Truck truck,
      Schedule schedule,
      AppUser requester,
      ScheduleExpenseType type,
      BigDecimal amount,
      LocalDateTime createdAt,
      ExpenseRepository expenses) {
    Expense expense = new Expense();
    expense.setTruck(truck);
    expense.setSchedule(schedule);
    expense.setRequester(requester);
    expense.setType(type);
    expense.setAmount(amount);
    expense.setDescription(type.getName() + " expense for " + truck.getLicensePlate());
    expense.setStatus(ApprovalStatus.APPROVED);
    expense.setSubmittedAt(createdAt.minusHours(2));
    expense.setApprovedAt(createdAt.minusHours(1));
    expenses.save(expense);
  }

  private void ensureReferenceSeeds(
      LocationRepository locations, GoodsRepository goodsCatalog) {
    if (locations.count() == 0) {
      createLocation(locations, "Supplier A", "Ha Noi", LocationType.SUPPLIER, "Ba Dinh, Ha Noi");
      createLocation(locations, "Supplier B", "Da Nang", LocationType.SUPPLIER, "Hai Chau, Da Nang");
      createLocation(locations, "Supplier C", "Ho Chi Minh City", LocationType.SUPPLIER, "District 1, Ho Chi Minh City");
      createLocation(locations, "Warehouse A", "Hai Phong", LocationType.WAREHOUSE, "Le Chan, Hai Phong");
      createLocation(locations, "Warehouse B", "Can Tho", LocationType.WAREHOUSE, "Ninh Kieu, Can Tho");
      createLocation(locations, "Warehouse C", "Binh Duong", LocationType.WAREHOUSE, "Thu Dau Mot, Binh Duong");
      createLocation(locations, "Customer A", "Hue", LocationType.CUSTOMER, "Phu Hoi, Hue");
      createLocation(locations, "Customer B", "Khanh Hoa", LocationType.CUSTOMER, "Nha Trang, Khanh Hoa");
      createLocation(locations, "Customer C", "Dong Nai", LocationType.CUSTOMER, "Bien Hoa, Dong Nai");
    }
    goodsCatalog.findByNameIgnoreCase("Diesel").orElseGet(() -> {
      Goods diesel = new Goods();
      diesel.setName("Diesel");
      diesel.setGoodCode("DIESEL");
      diesel.setDescription("Diesel fuel");
      return goodsCatalog.save(diesel);
    });
  }

  private Location createLocation(
      LocationRepository locations,
      String name,
      String province,
      LocationType type,
      String address) {
    Location location = new Location();
    location.setLocationName(name);
    location.setProvince(province);
    location.setStatus(LocationStatus.ACTIVE);
    location.setAddress(address);
    location.setLocationType(type);
    return locations.save(location);
  }

  private Location requiredLocation(LocationRepository locations, String name) {
    return locations
        .findByLocationNameIgnoreCase(name)
        .orElseThrow(() -> new IllegalStateException("Seed location is missing: " + name));
  }

  private void createAdvance(
      AppUser user,
      BigDecimal amount,
      LocalDate advanceDate,
      PayrollAdvanceRepository advances) {
    PayrollAdvance advance = new PayrollAdvance();
    advance.setUser(user);
    advance.setAmount(amount);
    advance.setAdvanceDate(advanceDate);
    advance.setNote("Default seed payroll advance");
    advances.save(advance);
  }
}
