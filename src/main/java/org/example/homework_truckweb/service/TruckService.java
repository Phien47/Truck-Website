package org.example.homework_truckweb.service;

import java.util.*;
import org.example.homework_truckweb.api.dto.TruckRequest;
import org.example.homework_truckweb.api.dto.TruckResponse;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.*;
import org.example.homework_truckweb.mapper.TruckMapper;
import org.example.homework_truckweb.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TruckService {
  private final TruckRepository trucks;
  private final UserRepository users;
  private final QueryDslReadRepository readRepository;
  private final TruckMapper mapper;

  public TruckService(
      TruckRepository t, UserRepository u, QueryDslReadRepository readRepository, TruckMapper m) {
    trucks = t;
    users = u;
    this.readRepository = readRepository;
    mapper = m;
  }

  public Page<TruckResponse> page(Pageable pageable) {
    return readRepository.trucks(pageable).map(mapper::toResponse);
  }

  public Page<TruckResponse> trucksForUser(UUID requestedUserId, String username, Pageable pageable) {
    AppUser actor = user(username);
    UUID driverId = requestedUserId == null ? actor.getId() : requestedUserId;
    if (!driverId.equals(actor.getId()) && !canViewOtherUsers(actor)) {
      throw new AppException(ErrorCode.FORBIDDEN, "You can view only your own trucks");
    }
    if (!users.existsById(driverId)) {
      throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + driverId);
    }
    return readRepository.trucksByDriver(driverId, pageable).map(mapper::toResponse);
  }

  public TruckResponse get(UUID id) {
    return mapper.toResponse(find(id));
  }

  public TruckResponse create(TruckRequest r) {
    if (trucks.existsByLicensePlate(r.licensePlate()))
      throw new AppException(ErrorCode.BAD_REQUEST, "License plate already exists");
    AppUser assignedDriver = driver(r.driverId());
    if (assignedDriver != null) {
      if (assignedDriver.getRole() != Role.DRIVER) {
        throw new AppException(ErrorCode.BAD_REQUEST, "Only drivers can be assigned to trucks");
      }
      if (!trucks.findByDriverId(assignedDriver.getId()).isEmpty()) {
        throw new AppException(
            ErrorCode.BAD_REQUEST, "Driver is already assigned to a truck");
      }
    }
    return mapper.toResponse(trucks.save(mapper.toEntity(r, assignedDriver)));
  }

  public TruckResponse assignDriver(UUID truckId, UUID driverId, String username) {
    AppUser actor = user(username);
    AppUser assignedDriver = driver(driverId);
    if (assignedDriver.getRole() != Role.DRIVER) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only drivers can be assigned to trucks");
    }
    if (actor.getRole().hasPermission(Permission.TRUCK_READ_OWN)
        && !actor.getId().equals(driverId)) {
      throw new AppException(ErrorCode.FORBIDDEN, "Drivers can assign only themselves");
    }

    Truck truck = find(truckId);
    if (truck.getDriver() != null) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Truck already has an assigned driver");
    }
    if (truck.getStatus() != TruckStatus.AVAILABLE) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only available trucks can be assigned");
    }

    List<Truck> previousTrucks = trucks.findByDriverId(driverId);
    if (previousTrucks.stream().anyMatch(x -> x.getStatus() == TruckStatus.IN_USE)) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "A driver using a truck cannot be reassigned");
    }
    previousTrucks.forEach(x -> x.setDriver(null));
    truck.setDriver(assignedDriver);
    return mapper.toResponse(trucks.save(truck));
  }

  public TruckResponse maintain(UUID truckId, String username) {
    AppUser actor = user(username);
    Truck truck = find(truckId);
    if (actor.getRole().hasPermission(Permission.TRUCK_READ_OWN)
        && (truck.getDriver() == null || !truck.getDriver().getId().equals(actor.getId()))) {
      throw new AppException(
          ErrorCode.FORBIDDEN, "Drivers can request maintenance only for their assigned trucks");
    }
    if (truck.getStatus() != TruckStatus.AVAILABLE) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Only available trucks can be maintained");
    }

    truck.setStatus(TruckStatus.UNDER_MAINTENANCE);
    return mapper.toResponse(truck);
  }

  public TruckResponse completeMaintain(UUID truckId, String username) {
    AppUser actor = user(username);
    Truck truck = find(truckId);
    if (actor.getRole().hasPermission(Permission.TRUCK_READ_OWN)
        && (truck.getDriver() == null || !truck.getDriver().getId().equals(actor.getId()))) {
      throw new AppException(
          ErrorCode.FORBIDDEN, "Drivers can complete maintenance only for their assigned trucks");
    }
    if (truck.getStatus() != TruckStatus.UNDER_MAINTENANCE) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Only trucks under maintenance can complete maintenance");
    }

    truck.setStatus(TruckStatus.AVAILABLE);
    return mapper.toResponse(trucks.save(truck));
  }

  public TruckResponse update(UUID id, TruckRequest r) {
    Truck truck = find(id);
    UUID currentDriverId = truck.getDriver() == null ? null : truck.getDriver().getId();
    if (r.driverId() != null && !r.driverId().equals(currentDriverId)) {
      throw new AppException(
          ErrorCode.BAD_REQUEST, "Use the driver assignment endpoint to change a truck's driver");
    }
    AppUser currentDriver = r.driverId() == null ? truck.getDriver() : driver(r.driverId());
    mapper.updateEntity(r, truck, currentDriver);
    return mapper.toResponse(trucks.save(truck));
  }

  public void delete(UUID id) {
    trucks.delete(find(id));
  }

  private AppUser driver(UUID id) {
    return id == null
        ? null
        : users
            .findById(id)
            .orElseThrow(
                () ->
                    new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + id));
  }

  private AppUser user(String username) {
    return users
        .findByUsername(username)
        .orElseThrow(
            () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + username));
  }

  private boolean canViewOtherUsers(AppUser user) {
    return user.getRole().hasPermission(Permission.USER_READ);
  }

  private Truck find(UUID id) {
    return trucks
        .findById(id)
        .orElseThrow(
            () -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Truck not found: " + id));
  }
}
