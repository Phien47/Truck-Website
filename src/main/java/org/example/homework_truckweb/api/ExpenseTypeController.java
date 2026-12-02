package org.example.homework_truckweb.api;

import jakarta.validation.Valid;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.*;
import org.example.homework_truckweb.domain.ScheduleExpenseType;
import org.example.homework_truckweb.exception.*;
import org.example.homework_truckweb.mapper.ExpenseTypeMapper;
import org.example.homework_truckweb.repository.ScheduleExpenseTypeRepository;
import org.example.homework_truckweb.repository.QueryDslReadRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/config/expense-types")
public class ExpenseTypeController {
  private final ScheduleExpenseTypeRepository types;
  private final QueryDslReadRepository readRepository;
  private final ExpenseTypeMapper mapper;

  public ExpenseTypeController(
      ScheduleExpenseTypeRepository types,
      QueryDslReadRepository readRepository,
      ExpenseTypeMapper mapper) {
    this.types = types;
    this.readRepository = readRepository;
    this.mapper = mapper;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('EXPENSE_TYPE_READ')")
  public Page<ExpenseTypeResponse> all(Pageable pageable) {
    return readRepository.expenseTypes(pageable).map(mapper::toResponse);
  }

  @PostMapping
  @PreAuthorize("hasAuthority('EXPENSE_TYPE_WRITE')")
  @ResponseStatus(HttpStatus.CREATED)
  public ExpenseTypeResponse create(@Valid @RequestBody ExpenseTypeRequest request) {
    if (types.existsByNameIgnoreCase(request.name()))
      throw new AppException(ErrorCode.BAD_REQUEST, "Expense type already exists");
    return mapper.toResponse(types.save(mapper.toEntity(request)));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAuthority('EXPENSE_TYPE_WRITE')")
  public ExpenseTypeResponse update(
      @PathVariable UUID id, @Valid @RequestBody ExpenseTypeRequest request) {
    ScheduleExpenseType type =
        types
            .findById(id)
            .orElseThrow(
                () ->
                    new AppException(
                        ErrorCode.RESOURCE_NOT_FOUND, "Expense type not found: " + id));
    mapper.updateEntity(request, type);
    return mapper.toResponse(types.save(type));
  }
}
