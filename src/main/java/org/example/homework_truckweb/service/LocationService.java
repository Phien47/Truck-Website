package org.example.homework_truckweb.service;

import java.util.UUID;
import org.example.homework_truckweb.api.dto.LocationRequest;
import org.example.homework_truckweb.api.dto.LocationResponse;
import org.example.homework_truckweb.domain.Location;
import org.example.homework_truckweb.domain.LocationType;
import org.example.homework_truckweb.domain.RouteTemplate;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.example.homework_truckweb.repository.LocationRepository;
import org.example.homework_truckweb.repository.InventoryTransactionRepository;
import org.example.homework_truckweb.repository.RouteTemplateRepository;
import org.example.homework_truckweb.repository.TransportOrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LocationService {
  private final LocationRepository locations;
  private final RouteTemplateRepository routes;
  private final InventoryTransactionRepository inventory;
  private final TransportOrderRepository transportOrders;

  public LocationService(
      LocationRepository locations,
      RouteTemplateRepository routes,
      InventoryTransactionRepository inventory,
      TransportOrderRepository transportOrders) {
    this.locations = locations;
    this.routes = routes;
    this.inventory = inventory;
    this.transportOrders = transportOrders;
  }

  public Page<LocationResponse> locations(Pageable pageable) {
    return locations.findAll(pageable).map(this::response);
  }

  public LocationResponse create(LocationRequest request) {
    if (locations.existsByLocationNameIgnoreCase(request.locationName().trim())) {
      throw new AppException(ErrorCode.BAD_REQUEST, "A location with this name already exists");
    }
    Location location = new Location();
    update(location, request);
    Location saved = locations.save(location);
    createAvailableRoutes();
    return response(saved);
  }

  public LocationResponse update(UUID id, LocationRequest request) {
    Location location = location(id);
    if (locations.existsByLocationNameIgnoreCaseAndIdNot(request.locationName().trim(), id)) {
      throw new AppException(ErrorCode.BAD_REQUEST, "A location with this name already exists");
    }
    update(location, request);
    createAvailableRoutes();
    return response(location);
  }

  public void delete(UUID id) {
    Location location = location(id);
    if (routes.existsByOriginLocation_IdOrDestinationLocation_Id(id, id)
        || inventory.existsByOriginLocation_IdOrDestinationLocation_Id(id, id)
        || transportOrders.existsByOriginLocation_IdOrDestinationLocation_Id(id, id)) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Locations used by routes or inventory transactions cannot be deleted");
    }
    locations.delete(location);
  }

  private void update(Location location, LocationRequest request) {
    location.setLocationName(request.locationName().trim());
    location.setProvince(request.province().trim());
    location.setStatus(request.status());
    location.setAddress(request.address().trim());
    location.setLocationType(request.locationType());
  }

  private void createAvailableRoutes() {
    var activeLocations = locations.findAll().stream()
        .filter(item -> item.getStatus() == org.example.homework_truckweb.domain.LocationStatus.ACTIVE)
        .toList();
    for (Location origin : activeLocations) {
      for (Location destination : activeLocations) {
        if (origin.getId().equals(destination.getId())
            || !routeTypesAreCompatible(origin.getLocationType(), destination.getLocationType())
            || routes.existsByOriginLocation_IdAndDestinationLocation_Id(origin.getId(), destination.getId())) {
          continue;
        }
        RouteTemplate route = new RouteTemplate();
        route.setName(origin.getProvince() + " - " + destination.getProvince());
        route.setOriginLocation(origin);
        route.setDestinationLocation(destination);
        route.setActive(true);
        routes.save(route);
      }
    }
  }

  private boolean routeTypesAreCompatible(LocationType origin, LocationType destination) {
    return switch (origin) {
      case SUPPLIER -> destination == LocationType.WAREHOUSE || destination == LocationType.CUSTOMER;
      case WAREHOUSE -> destination == LocationType.WAREHOUSE || destination == LocationType.CUSTOMER;
      case CUSTOMER -> destination == LocationType.SUPPLIER;
      case OTHER -> false;
    };
  }

  private Location location(UUID id) {
    return locations.findById(id)
        .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Location not found: " + id));
  }

  private LocationResponse response(Location location) {
    return new LocationResponse(
        location.getId(),
        location.getLocationName(),
        location.getProvince(),
        location.getStatus(),
        location.getAddress(),
        location.getLocationType());
  }
}
