package org.example.homework_truckweb.repository;

import java.util.*;
import org.example.homework_truckweb.domain.ScheduleExpenseType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleExpenseTypeRepository extends JpaRepository<ScheduleExpenseType, UUID> {
  boolean existsByNameIgnoreCase(String name);
}
