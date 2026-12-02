package org.example.homework_truckweb.api.dto;

import java.util.UUID;

public record RouteResponse(
    UUID id,
    String name,
    UUID originLocationId,
    String originLocationName,
    String originProvince,
    UUID destinationLocationId,
    String destinationLocationName,
    String destinationProvince,
    boolean active) {}
