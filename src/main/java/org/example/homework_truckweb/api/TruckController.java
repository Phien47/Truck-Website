package org.example.homework_truckweb.api;

import jakarta.validation.Valid;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.TruckRequest;
import org.example.homework_truckweb.api.dto.TruckResponse;
import org.example.homework_truckweb.api.dto.TruckDriverAssignmentRequest;
import org.example.homework_truckweb.service.TruckService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trucks")
public class TruckController {
  private final TruckService s;

  public TruckController(TruckService s) {
    this.s = s;
  }

  @GetMapping({"", "/page"})
  @PreAuthorize("hasAuthority('TRUCK_READ')")
  public Page<TruckResponse> page(Pageable pageable) {
    return s.page(pageable);
  }

  @GetMapping("/me")
  @PreAuthorize("hasAuthority('TRUCK_READ_OWN')")
  public Page<TruckResponse> myTrucks(
      @RequestParam(required = false) UUID userId, Authentication authentication, Pageable pageable) {
    return s.trucksForUser(userId, authentication.getName(), pageable);
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAuthority('TRUCK_READ')")
  public TruckResponse get(@PathVariable UUID id) {
    return s.get(id);
  }

  @PostMapping
  @PreAuthorize("hasAuthority('TRUCK_CREATE')")
  @ResponseStatus(HttpStatus.CREATED)
  public TruckResponse create(@Valid @RequestBody TruckRequest r) {
    return s.create(r);
  }

  @PutMapping("/{id}/assign")
  @PreAuthorize("hasAuthority('TRUCK_ASSIGN')")
  public TruckResponse assignDriver(
      @PathVariable UUID id,
      @Valid @RequestBody TruckDriverAssignmentRequest request,
      Authentication authentication) {
    return s.assignDriver(id, request.driverId(), authentication.getName());
  }

  @PostMapping("/{id}/maintain")
  @PreAuthorize("hasAuthority('TRUCK_MAINTAIN')")
  public TruckResponse maintain(@PathVariable UUID id, Authentication authentication) {
    return s.maintain(id, authentication.getName());
  }

  @PostMapping("/{id}/complete-maintain")
  @PreAuthorize("hasAuthority('TRUCK_MAINTAIN')")
  public TruckResponse completeMaintain(@PathVariable UUID id, Authentication authentication) {
    return s.completeMaintain(id, authentication.getName());
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAuthority('TRUCK_UPDATE')")
  public TruckResponse update(@PathVariable UUID id, @Valid @RequestBody TruckRequest r) {
    return s.update(id, r);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasAuthority('TRUCK_DELETE')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id) {
    s.delete(id);
  }
}
