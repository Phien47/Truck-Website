package org.example.homework_truckweb.mapper;

import org.example.homework_truckweb.api.dto.ExpenseTypeRequest;
import org.example.homework_truckweb.api.dto.ExpenseTypeResponse;
import org.example.homework_truckweb.domain.ScheduleExpenseType;
import org.springframework.stereotype.Component;

@Component
public class ExpenseTypeMapper {
  public ScheduleExpenseType toEntity(ExpenseTypeRequest request) {
    ScheduleExpenseType type = new ScheduleExpenseType();
    updateEntity(request, type);
    return type;
  }

  public void updateEntity(ExpenseTypeRequest request, ScheduleExpenseType type) {
    type.setName(request.name());
    type.setActive(request.active());
  }

  public ExpenseTypeResponse toResponse(ScheduleExpenseType type) {
    return new ExpenseTypeResponse(type.getId(), type.getName(), type.isActive());
  }
}
