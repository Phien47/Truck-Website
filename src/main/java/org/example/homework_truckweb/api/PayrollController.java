package org.example.homework_truckweb.api;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.*;
import org.example.homework_truckweb.service.PayrollService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payroll")
public class PayrollController {
  private final PayrollService service;

  public PayrollController(PayrollService service) {
    this.service = service;
  }

  @PostMapping("/advances")
  @PreAuthorize("hasAuthority('PAYROLL_ADVANCE_SUBMIT')")
  @ResponseStatus(HttpStatus.CREATED)
  PayrollAdvanceResponse addAdvance(
      @Valid @RequestBody PayrollAdvanceRequest request, Authentication authentication) {
    return service.addAdvance(request, authentication.getName());
  }

  @GetMapping("/advances/me")
  @PreAuthorize("hasAuthority('PAYROLL_ADVANCE_READ_OWN')")
  List<PayrollAdvanceResponse> myAdvances(
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to,
      Authentication authentication) {
    return service.myAdvances(authentication.getName(), from, to);
  }

  @GetMapping("/advances")
  @PreAuthorize("hasAuthority('PAYROLL_ADVANCE_REVIEW')")
  List<PayrollAdvanceResponse> advances(
      @RequestParam(required = false) UUID userId,
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to,
      Authentication authentication) {
    return service.advancesForReview(userId, from, to, authentication.getName());
  }

  @PatchMapping("/advances/{id}/status")
  @PreAuthorize("hasAuthority('PAYROLL_ADVANCE_REVIEW')")
  PayrollAdvanceResponse advanceStatus(
      @PathVariable UUID id,
      @Valid @RequestBody PayrollAdvanceStatusRequest request,
      Authentication authentication) {
    return service.updateAdvanceStatus(id, request.status(), authentication.getName());
  }

  @GetMapping("/{userId}")
  @PreAuthorize("hasAuthority('PAYROLL_READ')")
  PayrollReportResponse report(
      @PathVariable UUID userId, @RequestParam LocalDate from, @RequestParam LocalDate to) {
    return service.report(userId, from, to);
  }
}
