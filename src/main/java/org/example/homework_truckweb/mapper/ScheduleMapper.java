package org.example.homework_truckweb.mapper;

import java.math.BigDecimal;
import org.example.homework_truckweb.api.dto.ScheduleRequest;
import org.example.homework_truckweb.api.dto.ScheduleResponse;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.RouteTemplate;
import org.example.homework_truckweb.domain.Schedule;
import org.example.homework_truckweb.domain.Truck;
import org.springframework.stereotype.Component;

@Component
public class ScheduleMapper {
  public Schedule toEntity(
      ScheduleRequest request, RouteTemplate route, Truck truck, AppUser driver) {
    Schedule schedule = new Schedule();
    schedule.setRoute(route);
    schedule.setTruck(truck);
    schedule.setDriver(driver);
    schedule.setScheduledAt(request.scheduledAt());
    schedule.setScheduleSalary(
        request.scheduleSalary() == null ? BigDecimal.ZERO : request.scheduleSalary());
    return schedule;
  }

  public ScheduleResponse toResponse(Schedule schedule) {
    RouteTemplate route = schedule.getRoute();
    return new ScheduleResponse(
        schedule.getId(),
        route == null ? null : route.getId(),
        route == null ? null : route.getName(),
        schedule.getTruck().getId(),
        schedule.getDriver().getId(),
        schedule.getScheduledAt(),
        schedule.getStartAt(),
        schedule.getEndAt(),
        schedule.getScheduleSalary(),
        schedule.getDocumentUrls(),
        schedule.getStatus());
  }
}
