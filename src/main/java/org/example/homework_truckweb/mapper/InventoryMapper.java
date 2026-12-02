package org.example.homework_truckweb.mapper;

import java.time.LocalDateTime;
import org.example.homework_truckweb.api.dto.InventoryRequest;
import org.example.homework_truckweb.api.dto.InventoryResponse;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.Goods;
import org.example.homework_truckweb.domain.InventoryTransaction;
import org.springframework.stereotype.Component;

@Component
public class InventoryMapper {
  public InventoryTransaction toEntity(
      InventoryRequest request,
      Goods goods,
      AppUser responsible) {
    InventoryTransaction transaction = new InventoryTransaction();
    transaction.setDirection(request.direction());
    transaction.setGoods(goods);
    transaction.setQuantity(request.quantity());
    transaction.setOccurredAt(LocalDateTime.now());
    transaction.setResponsible(responsible);
    return transaction;
  }

  public InventoryResponse toResponse(InventoryTransaction transaction) {
    var origin = transaction.getOriginLocation();
    var destination = transaction.getDestinationLocation();
    var schedule = transaction.getSchedule();
    return new InventoryResponse(
        transaction.getId(),
        transaction.getDirection(),
        transaction.getGoods().getId(),
        transaction.getGoods().getName(),
        transaction.getQuantity(),
        origin == null ? null : origin.getId(),
        origin == null ? null : origin.getLocationName(),
        origin == null ? null : origin.getProvince(),
        destination == null ? null : destination.getId(),
        destination == null ? null : destination.getLocationName(),
        destination == null ? null : destination.getProvince(),
        transaction.getOccurredAt(),
        transaction.getResponsible().getId(),
        schedule == null ? null : schedule.getId(),
        schedule == null || schedule.getRoute() == null ? null : schedule.getRoute().getName());
  }
}
