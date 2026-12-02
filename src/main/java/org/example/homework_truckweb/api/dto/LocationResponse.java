package org.example.homework_truckweb.api.dto;

import java.util.UUID;
import org.example.homework_truckweb.domain.LocationStatus;
import org.example.homework_truckweb.domain.LocationType;

public record LocationResponse(
    UUID id,
    String locationName,
    String province,
    LocationStatus status,
    String address,
    LocationType locationType) {}
