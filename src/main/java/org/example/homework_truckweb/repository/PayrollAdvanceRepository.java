package org.example.homework_truckweb.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.example.homework_truckweb.domain.PayrollAdvance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PayrollAdvanceRepository extends JpaRepository<PayrollAdvance, UUID> {
  List<PayrollAdvance> findByUserIdAndAdvanceDateBetween(UUID userId, LocalDate from, LocalDate to);

  @Query("""
      select a from PayrollAdvance a
      where (:userId is null or a.user.id = :userId)
        and (:fromTime is null or a.submittedAt >= :fromTime)
        and (:toTime is null or a.submittedAt < :toTime)
      order by a.submittedAt desc
      """)
  List<PayrollAdvance> findForReview(
      @Param("userId") UUID userId,
      @Param("fromTime") LocalDateTime fromTime,
      @Param("toTime") LocalDateTime toTime);
}
