package org.example.homework_truckweb.mapper;

import org.example.homework_truckweb.api.dto.TruckResponse;
import org.example.homework_truckweb.api.dto.TruckRequest;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.Truck;
import org.springframework.stereotype.Component;

@Component
public class TruckMapper {
  public Truck toEntity(TruckRequest request, AppUser driver) {
    Truck truck = new Truck();
    updateEntity(request, truck, driver);
    return truck;
  }

  public void updateEntity(TruckRequest request, Truck truck, AppUser driver) {
    truck.setLicensePlate(request.licensePlate());
    truck.setCapacity(request.capacity());
    truck.setStatus(request.status());
    truck.setDriver(driver);
  }

  public TruckResponse toResponse(Truck truck) {
    AppUser driver = truck.getDriver();
    return new TruckResponse(
        truck.getId(),
        truck.getLicensePlate(),
        truck.getCapacity(),
        truck.getStatus(),
        driver == null ? null : driver.getId(),
        driver == null ? null : driver.getFullName());
  }
}
