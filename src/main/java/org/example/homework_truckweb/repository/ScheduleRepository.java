package org.example.homework_truckweb.repository;

import java.time.*;
import java.util.*;
import org.example.homework_truckweb.domain.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleRepository extends JpaRepository<Schedule, UUID> {
  List<Schedule> findByTruckIdAndScheduledAtBetween(
      UUID truckId, LocalDateTime from, LocalDateTime to);

  List<Schedule> findByScheduledAtBetween(LocalDateTime from, LocalDateTime to);

  List<Schedule> findByDriverIdOrderByScheduledAtDesc(UUID driverId);

  boolean existsByDriverIdAndStartAtIsNotNullAndEndAtIsNull(UUID driverId);

  List<Schedule> findByDriverIdAndScheduledAtBetween(
      UUID driverId, LocalDateTime from, LocalDateTime to);

  List<Schedule> findByDriverIdAndEndAtGreaterThanEqualAndEndAtLessThan(
      UUID driverId, LocalDateTime from, LocalDateTime toExclusive);

  long countByStatus(org.example.homework_truckweb.domain.ApprovalStatus status);
}
