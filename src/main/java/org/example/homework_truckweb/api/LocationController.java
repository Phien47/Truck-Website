package org.example.homework_truckweb.api;

import jakarta.validation.Valid;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.LocationRequest;
import org.example.homework_truckweb.api.dto.LocationResponse;
import org.example.homework_truckweb.service.LocationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/locations")
public class LocationController {
  private final LocationService locations;

  public LocationController(LocationService locations) {
    this.locations = locations;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('LOCATION_READ')")
  public Page<LocationResponse> locations(Pageable pageable) {
    return locations.locations(pageable);
  }

  @PostMapping
  @PreAuthorize("hasAuthority('LOCATION_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  public LocationResponse create(@Valid @RequestBody LocationRequest request) {
    return locations.create(request);
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAuthority('LOCATION_WRITE')")
  public LocationResponse update(
      @PathVariable UUID id, @Valid @RequestBody LocationRequest request) {
    return locations.update(id, request);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasAuthority('LOCATION_WRITE')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id) {
    locations.delete(id);
  }
}
