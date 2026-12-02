package org.example.homework_truckweb.service;

import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.ApprovalStatus;
import org.example.homework_truckweb.domain.Schedule;
import org.example.homework_truckweb.mapper.ScheduleMapper;
import org.example.homework_truckweb.repository.InventoryTransactionRepository;
import org.example.homework_truckweb.repository.ScheduleGoodsRepository;
import org.example.homework_truckweb.repository.ScheduleRepository;
import org.junit.jupiter.api.Test;

class OperationsServiceScheduleGoodsTest {
  @Test
  void scheduleCanBeApprovedWhenTransportOrderIsAssignedAndSalaryIsPositive() {
    UUID scheduleId = UUID.randomUUID();
    Schedule schedule = mock(Schedule.class);
    AppUser driver = mock(AppUser.class);
    ScheduleRepository schedules = mock(ScheduleRepository.class);
    InventoryTransactionRepository inventory = mock(InventoryTransactionRepository.class);
    ScheduleGoodsRepository scheduleGoods = mock(ScheduleGoodsRepository.class);
    when(schedules.findById(scheduleId)).thenReturn(Optional.of(schedule));
    when(schedule.getStatus()).thenReturn(ApprovalStatus.PENDING);
    when(schedule.getDriver()).thenReturn(driver);
    when(schedule.getScheduleSalary()).thenReturn(BigDecimal.ONE);
    when(driver.getUsername()).thenReturn("driver");
    when(inventory.existsBySchedule_Id(scheduleId)).thenReturn(false);
    when(scheduleGoods.existsBySchedule_Id(scheduleId)).thenReturn(true);

    OperationsService service = new OperationsService(
        null, schedules, null, inventory, null, null, null, null, null,
        mock(ScheduleMapper.class), null, null, null, null, scheduleGoods);

    service.scheduleStatus(scheduleId, ApprovalStatus.APPROVED, "manager");

    verify(schedule).setStatus(ApprovalStatus.APPROVED);
  }
}
