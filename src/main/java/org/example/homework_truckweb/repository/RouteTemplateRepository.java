package org.example.homework_truckweb.repository;

import java.util.*;
import org.example.homework_truckweb.domain.RouteTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RouteTemplateRepository extends JpaRepository<RouteTemplate, UUID> {
  boolean existsByNameIgnoreCase(String name);
  boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
  boolean existsByOriginLocation_IdOrDestinationLocation_Id(UUID originId, UUID destinationId);
  boolean existsByOriginLocation_IdAndDestinationLocation_Id(UUID originId, UUID destinationId);
  Optional<RouteTemplate> findByOriginLocation_IdAndDestinationLocation_IdAndActiveTrue(
      UUID originId, UUID destinationId);
}
