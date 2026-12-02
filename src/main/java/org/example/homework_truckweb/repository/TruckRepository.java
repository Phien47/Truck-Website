package org.example.homework_truckweb.repository;

import java.util.UUID;
import java.util.List;
import org.example.homework_truckweb.domain.Truck;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TruckRepository extends JpaRepository<Truck, UUID> {
  boolean existsByLicensePlate(String licensePlate);

  List<Truck> findByDriverId(UUID driverId);
}
