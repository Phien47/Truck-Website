package org.example.homework_truckweb.mapper;

import org.example.homework_truckweb.api.dto.RouteRequest;
import org.example.homework_truckweb.api.dto.RouteResponse;
import org.example.homework_truckweb.domain.Location;
import org.example.homework_truckweb.domain.RouteTemplate;
import org.springframework.stereotype.Component;

@Component
public class RouteMapper {
  public RouteTemplate toEntity(
      RouteRequest request, Location origin, Location destination) {
    RouteTemplate route = new RouteTemplate();
    updateEntity(request, route, origin, destination);
    return route;
  }

  public void updateEntity(
      RouteRequest request, RouteTemplate route, Location origin, Location destination) {
    route.setName(origin.getProvince() + " - " + destination.getProvince());
    route.setOriginLocation(origin);
    route.setDestinationLocation(destination);
    route.setActive(request.active());
  }

  public RouteResponse toResponse(RouteTemplate route) {
    return new RouteResponse(
        route.getId(),
        route.getName(),
        route.getOriginLocation().getId(),
        route.getOriginLocation().getLocationName(),
        route.getOriginLocation().getProvince(),
        route.getDestinationLocation().getId(),
        route.getDestinationLocation().getLocationName(),
        route.getDestinationLocation().getProvince(),
        route.isActive());
  }
}
