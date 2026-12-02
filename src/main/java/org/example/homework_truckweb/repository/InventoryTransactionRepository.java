package org.example.homework_truckweb.repository;

import java.util.*;
import org.example.homework_truckweb.domain.InventoryTransaction;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, UUID> {
  List<InventoryTransaction> findByGoods_NameContainingIgnoreCase(String name);
  boolean existsByGoods_Id(UUID goodsId);
  boolean existsBySchedule_Id(UUID scheduleId);
  boolean existsByOriginLocation_IdOrDestinationLocation_Id(UUID originId, UUID destinationId);

  @Query(
      """
      select coalesce(sum(case when t.direction = org.example.homework_truckweb.domain.InventoryDirection.INBOUND
        then t.quantity when t.direction = org.example.homework_truckweb.domain.InventoryDirection.OUTBOUND
        then -t.quantity else 0 end), 0)
      from InventoryTransaction t
      where lower(t.goods.name) = lower(:goodsName) and t.schedule is not null
      """)
  java.math.BigDecimal currentBalance(@Param("goodsName") String goodsName);
}
