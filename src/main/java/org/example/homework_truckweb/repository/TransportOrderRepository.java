package org.example.homework_truckweb.repository;

import java.util.UUID;
import org.example.homework_truckweb.domain.TransportOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransportOrderRepository extends JpaRepository<TransportOrder, UUID> {
  boolean existsByOriginLocation_IdOrDestinationLocation_Id(UUID originId, UUID destinationId);
}
