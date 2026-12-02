package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.example.homework_truckweb.domain.LocationStatus;
import org.example.homework_truckweb.domain.LocationType;

public record LocationRequest(
    @NotBlank String locationName,
    @NotBlank String province,
    @NotNull LocationStatus status,
    @NotBlank String address,
    @NotNull LocationType locationType) {}
