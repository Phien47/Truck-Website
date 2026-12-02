package org.example.homework_truckweb.mapper;

import org.example.homework_truckweb.api.dto.PayrollAdvanceRequest;
import org.example.homework_truckweb.api.dto.PayrollAdvanceResponse;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.PayrollAdvance;
import org.springframework.stereotype.Component;

@Component
public class PayrollAdvanceMapper {
  public PayrollAdvance toEntity(PayrollAdvanceRequest request, AppUser user) {
    PayrollAdvance advance = new PayrollAdvance();
    advance.setUser(user);
    advance.setAmount(request.amount());
    advance.setNote(request.note());
    return advance;
  }

  public PayrollAdvanceResponse toResponse(PayrollAdvance advance) {
    AppUser user = advance.getUser();
    return new PayrollAdvanceResponse(
        advance.getId(),
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        advance.getAmount(),
        advance.getAdvanceDate(),
        advance.getNote(),
        advance.getStatus(),
        advance.getSubmittedAt(),
        advance.getApprovedAt());
  }
}
