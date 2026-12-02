package org.example.homework_truckweb.repository;

import java.util.UUID;
import java.util.List;
import org.example.homework_truckweb.domain.InventoryEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryEventRepository extends JpaRepository<InventoryEvent, UUID> {
  List<InventoryEvent> findAllByTransportOrder_IdOrderByCreatedAtAsc(UUID transportOrderId);
}
