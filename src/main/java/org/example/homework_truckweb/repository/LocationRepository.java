package org.example.homework_truckweb.repository;

import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.Location;
import org.example.homework_truckweb.domain.LocationType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationRepository extends JpaRepository<Location, UUID> {
  Optional<Location> findByLocationNameIgnoreCase(String locationName);
  Optional<Location> findByProvinceIgnoreCase(String province);
  boolean existsByLocationNameIgnoreCaseAndIdNot(String locationName, UUID id);
  boolean existsByLocationNameIgnoreCase(String locationName);
  boolean existsByLocationType(LocationType locationType);
}
