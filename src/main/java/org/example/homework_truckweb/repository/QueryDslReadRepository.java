package org.example.homework_truckweb.repository;

import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.InventoryBalanceResponse;
import org.example.homework_truckweb.domain.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public class QueryDslReadRepository {
  private final JPAQueryFactory queryFactory;

  public QueryDslReadRepository(JPAQueryFactory queryFactory) {
    this.queryFactory = queryFactory;
  }

  public Page<Truck> trucks(Pageable pageable) {
    QTruck truck = QTruck.truck;
    List<Truck> content =
        queryFactory
            .selectFrom(truck)
            .leftJoin(truck.driver)
            .fetchJoin()
            .orderBy(truck.licensePlate.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    return page(content, queryFactory.select(truck.count()).from(truck).fetchOne(), pageable);
  }

  public Page<Truck> trucksByDriver(UUID driverId, Pageable pageable) {
    QTruck truck = QTruck.truck;
    var predicate = truck.driver.id.eq(driverId);
    List<Truck> content =
        queryFactory
            .selectFrom(truck)
            .leftJoin(truck.driver)
            .fetchJoin()
            .where(predicate)
            .orderBy(truck.licensePlate.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    Long total = queryFactory.select(truck.count()).from(truck).where(predicate).fetchOne();
    return page(content, total, pageable);
  }

  public Page<AppUser> users(Pageable pageable) {
    QAppUser user = QAppUser.appUser;
    List<AppUser> content =
        queryFactory
            .selectFrom(user)
            .orderBy(user.username.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    return page(content, queryFactory.select(user.count()).from(user).fetchOne(), pageable);
  }

  public Page<RouteTemplate> routes(Pageable pageable) {
    QRouteTemplate route = QRouteTemplate.routeTemplate;
    List<RouteTemplate> content =
        queryFactory
            .selectFrom(route)
            .orderBy(route.name.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    return page(content, queryFactory.select(route.count()).from(route).fetchOne(), pageable);
  }

  public Page<ScheduleExpenseType> expenseTypes(Pageable pageable) {
    QScheduleExpenseType type = QScheduleExpenseType.scheduleExpenseType;
    List<ScheduleExpenseType> content =
        queryFactory
            .selectFrom(type)
            .orderBy(type.name.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    return page(content, queryFactory.select(type.count()).from(type).fetchOne(), pageable);
  }

  public Page<Schedule> schedules(Pageable pageable) {
    QSchedule schedule = QSchedule.schedule;
    List<Schedule> content =
        queryFactory
            .selectFrom(schedule)
            .leftJoin(schedule.route)
            .fetchJoin()
            .leftJoin(schedule.truck)
            .fetchJoin()
            .leftJoin(schedule.driver)
            .fetchJoin()
            .orderBy(schedule.scheduledAt.desc(), schedule.id.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    return page(content, queryFactory.select(schedule.count()).from(schedule).fetchOne(), pageable);
  }

  public Page<Schedule> schedulesByDriver(UUID driverId, Pageable pageable) {
    QSchedule schedule = QSchedule.schedule;
    List<Schedule> content =
        queryFactory
            .selectFrom(schedule)
            .leftJoin(schedule.route)
            .fetchJoin()
            .leftJoin(schedule.truck)
            .fetchJoin()
            .leftJoin(schedule.driver)
            .fetchJoin()
            .where(schedule.driver.id.eq(driverId))
            .orderBy(schedule.scheduledAt.desc(), schedule.id.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    Long total =
        queryFactory
            .select(schedule.count())
            .from(schedule)
            .where(schedule.driver.id.eq(driverId))
            .fetchOne();
    return page(content, total, pageable);
  }

  public Page<Schedule> schedulesForTruck(
      UUID truckId, LocalDateTime from, LocalDateTime to, Pageable pageable) {
    QSchedule schedule = QSchedule.schedule;
    var predicate =
        schedule.truck.id.eq(truckId).and(schedule.scheduledAt.between(from, to));
    List<Schedule> content =
        queryFactory
            .selectFrom(schedule)
            .leftJoin(schedule.route)
            .fetchJoin()
            .leftJoin(schedule.truck)
            .fetchJoin()
            .leftJoin(schedule.driver)
            .fetchJoin()
            .where(predicate)
            .orderBy(schedule.scheduledAt.desc(), schedule.id.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    Long total =
        queryFactory.select(schedule.count()).from(schedule).where(predicate).fetchOne();
    return page(content, total, pageable);
  }

  public Page<Schedule> schedulesBetween(
      LocalDateTime from, LocalDateTime to, Pageable pageable) {
    QSchedule schedule = QSchedule.schedule;
    var predicate = schedule.scheduledAt.between(from, to);
    List<Schedule> content =
        queryFactory
            .selectFrom(schedule)
            .leftJoin(schedule.route)
            .fetchJoin()
            .leftJoin(schedule.truck)
            .fetchJoin()
            .leftJoin(schedule.driver)
            .fetchJoin()
            .where(predicate)
            .orderBy(schedule.scheduledAt.desc(), schedule.id.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    Long total =
        queryFactory.select(schedule.count()).from(schedule).where(predicate).fetchOne();
    return page(content, total, pageable);
  }

  public Page<Expense> expenses(Pageable pageable) {
    QExpense expense = QExpense.expense;
    List<Expense> content =
        queryFactory
            .selectFrom(expense)
            .leftJoin(expense.truck)
            .fetchJoin()
            .leftJoin(expense.schedule)
            .fetchJoin()
            .leftJoin(expense.requester)
            .fetchJoin()
            .leftJoin(expense.type)
            .fetchJoin()
            .orderBy(expense.submittedAt.desc(), expense.id.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    return page(content, queryFactory.select(expense.count()).from(expense).fetchOne(), pageable);
  }

  public Page<Expense> expensesByRequester(UUID requesterId, Pageable pageable) {
    QExpense expense = QExpense.expense;
    var predicate = expense.requester.id.eq(requesterId);
    List<Expense> content =
        queryFactory
            .selectFrom(expense)
            .leftJoin(expense.truck)
            .fetchJoin()
            .leftJoin(expense.schedule)
            .fetchJoin()
            .leftJoin(expense.requester)
            .fetchJoin()
            .leftJoin(expense.type)
            .fetchJoin()
            .where(predicate)
            .orderBy(expense.submittedAt.desc(), expense.id.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    Long total = queryFactory.select(expense.count()).from(expense).where(predicate).fetchOne();
    return page(content, total, pageable);
  }

  public Page<Expense> expensesByTruck(UUID truckId, Pageable pageable) {
    QExpense expense = QExpense.expense;
    var predicate = expense.truck.id.eq(truckId);
    List<Expense> content =
        queryFactory
            .selectFrom(expense)
            .leftJoin(expense.truck)
            .fetchJoin()
            .leftJoin(expense.schedule)
            .fetchJoin()
            .leftJoin(expense.requester)
            .fetchJoin()
            .leftJoin(expense.type)
            .fetchJoin()
            .where(predicate)
            .orderBy(expense.submittedAt.desc(), expense.id.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    Long total = queryFactory.select(expense.count()).from(expense).where(predicate).fetchOne();
    return page(content, total, pageable);
  }

  public BigDecimal totalExpensesByTruck(UUID truckId) {
    QExpense expense = QExpense.expense;
    BigDecimal total =
        queryFactory
            .select(expense.amount.sum())
            .from(expense)
            .where(expense.truck.id.eq(truckId))
            .fetchOne();
    return total == null ? BigDecimal.ZERO : total;
  }

  public Page<InventoryTransaction> inventory(String search, Pageable pageable) {
    QInventoryTransaction transaction = QInventoryTransaction.inventoryTransaction;
    QSchedule schedule = new QSchedule("inventorySchedule");
    QRouteTemplate route = new QRouteTemplate("inventoryRoute");
    var query =
        queryFactory
            .selectFrom(transaction)
            .leftJoin(transaction.goods).fetchJoin()
            .leftJoin(transaction.originLocation).fetchJoin()
            .leftJoin(transaction.destinationLocation).fetchJoin()
            .leftJoin(transaction.responsible).fetchJoin()
            .leftJoin(transaction.schedule, schedule).fetchJoin()
            .leftJoin(schedule.route, route).fetchJoin()
            .leftJoin(route.originLocation).fetchJoin()
            .leftJoin(route.destinationLocation).fetchJoin();
    if (search != null && !search.isBlank()) {
      query.where(transaction.goods.name.containsIgnoreCase(search));
    }
    List<InventoryTransaction> content =
        query
            .orderBy(transaction.occurredAt.desc(), transaction.id.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    var count = queryFactory.select(transaction.count()).from(transaction);
    if (search != null && !search.isBlank()) {
      count.where(transaction.goods.name.containsIgnoreCase(search));
    }
    return page(content, count.fetchOne(), pageable);
  }

  public Page<InventoryBalanceResponse> inventoryBalances(Pageable pageable) {
    QInventoryTransaction transaction = QInventoryTransaction.inventoryTransaction;
    NumberExpression<BigDecimal> signedQuantity =
        new CaseBuilder()
            .when(transaction.direction.eq(InventoryDirection.INBOUND))
            .then(transaction.quantity)
            .when(transaction.direction.eq(InventoryDirection.OUTBOUND))
            .then(transaction.quantity.negate())
            .otherwise(BigDecimal.ZERO);
    NumberExpression<BigDecimal> balance = signedQuantity.sum();
    List<Tuple> rows =
        queryFactory
            .select(transaction.goods.name, balance)
            .from(transaction)
            .where(transaction.schedule.isNotNull())
            .groupBy(transaction.goods.name)
            .orderBy(transaction.goods.name.asc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    List<InventoryBalanceResponse> content =
        rows.stream()
            .map(
                row ->
                    new InventoryBalanceResponse(
                        row.get(transaction.goods.name), row.get(balance)))
            .toList();
    Long total =
        queryFactory
            .select(transaction.goods.name.countDistinct())
            .from(transaction)
            .where(transaction.schedule.isNotNull())
            .fetchOne();
    return page(content, total, pageable);
  }

  private static <T> Page<T> page(List<T> content, Long total, Pageable pageable) {
    return new PageImpl<>(content, pageable, total == null ? 0 : total);
  }
}
