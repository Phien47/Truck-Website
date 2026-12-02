package org.example.homework_truckweb.repository;

import java.util.*;
import org.example.homework_truckweb.domain.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
  boolean existsByScheduleId(UUID scheduleId);

  List<Expense> findByTruckId(UUID truckId);

  List<Expense> findByRequesterIdOrderBySubmittedAtDesc(UUID requesterId);

  List<Expense> findByTruck_Driver_IdAndApprovedAtGreaterThanEqualAndApprovedAtLessThanAndStatus(
      UUID driverId,
      java.time.LocalDateTime from,
      java.time.LocalDateTime to,
      org.example.homework_truckweb.domain.ApprovalStatus status);

  long countByStatus(org.example.homework_truckweb.domain.ApprovalStatus status);
}
