package org.example.homework_truckweb.mapper;

import org.example.homework_truckweb.api.dto.ExpenseRequest;
import org.example.homework_truckweb.api.dto.ExpenseResponse;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.Expense;
import org.example.homework_truckweb.domain.Schedule;
import org.example.homework_truckweb.domain.ScheduleExpenseType;
import org.example.homework_truckweb.domain.Truck;
import org.springframework.stereotype.Component;

@Component
public class ExpenseMapper {
  public Expense toEntity(
      ExpenseRequest request,
      Truck truck,
      Schedule schedule,
      AppUser requester,
      ScheduleExpenseType type) {
    Expense expense = new Expense();
    expense.setTruck(truck);
    expense.setSchedule(schedule);
    expense.setRequester(requester);
    expense.setAmount(request.amount());
    expense.setType(type);
    expense.setDescription(request.description());
    return expense;
  }

  public ExpenseResponse toResponse(Expense expense) {
    return new ExpenseResponse(
        expense.getId(),
        expense.getTruck().getId(),
        expense.getSchedule() == null ? null : expense.getSchedule().getId(),
        expense.getRequester().getId(),
        expense.getAmount(),
        expense.getType().getId(),
        expense.getType().getName(),
        expense.getDescription(),
        expense.getStatus());
  }
}
