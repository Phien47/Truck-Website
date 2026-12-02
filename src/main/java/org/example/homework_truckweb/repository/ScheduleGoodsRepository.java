package org.example.homework_truckweb.repository;

import java.util.UUID;
import java.util.Optional;
import org.example.homework_truckweb.domain.ScheduleGoods;
import org.example.homework_truckweb.domain.ScheduleGoodsStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScheduleGoodsRepository extends JpaRepository<ScheduleGoods, UUID> {
  boolean existsByTransportOrder_Id(UUID transportOrderId);
  boolean existsBySchedule_Id(UUID scheduleId);
  Optional<ScheduleGoods> findByTransportOrder_Id(UUID transportOrderId);
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select assignment from ScheduleGoods assignment where assignment.transportOrder.id = :transportOrderId")
  Optional<ScheduleGoods> findByTransportOrderIdForUpdate(@Param("transportOrderId") UUID transportOrderId);
  java.util.List<ScheduleGoods> findAllBySchedule_Id(UUID scheduleId);
  java.util.List<ScheduleGoods> findAllByStatus(ScheduleGoodsStatus status);
}
