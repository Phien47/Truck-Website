package org.example.homework_truckweb.domain;

import java.util.Set;

public enum Role {
  ADMIN(
      Permission.TRUCK_READ, Permission.TRUCK_CREATE, Permission.TRUCK_UPDATE,
      Permission.TRUCK_DELETE, Permission.TRUCK_ASSIGN, Permission.TRUCK_MAINTAIN,
      Permission.ROUTE_READ, Permission.ROUTE_WRITE, Permission.LOCATION_READ,
      Permission.LOCATION_WRITE, Permission.SCHEDULE_READ, Permission.SCHEDULE_CREATE,
      Permission.SCHEDULE_READ_OWN, Permission.SCHEDULE_APPROVE, Permission.SCHEDULE_SALARY_WRITE,
      Permission.DOCUMENT_UPLOAD, Permission.EXPENSE_READ,
      Permission.EXPENSE_READ_OWN, Permission.EXPENSE_TYPE_READ,
      Permission.EXPENSE_TYPE_WRITE, Permission.INVENTORY_READ, Permission.INVENTORY_WRITE,
      Permission.INVENTORY_EVENT_WRITE, Permission.INVENTORY_EXPORT, Permission.USER_READ, Permission.USER_WRITE,
      Permission.USER_SALARY_READ, Permission.USER_SALARY_WRITE,
      Permission.PAYROLL_READ, Permission.PAYROLL_ADVANCE_REVIEW, Permission.REPORT_READ,
      Permission.NOTIFICATION_READ, Permission.DOCUMENT_READ, Permission.DOCUMENT_READ_ALL),
  ACCOUNTANT(
      Permission.TRUCK_READ, Permission.ROUTE_READ, Permission.SCHEDULE_READ,
      Permission.SCHEDULE_READ_OWN, Permission.SCHEDULE_APPROVE, Permission.EXPENSE_READ,
      Permission.EXPENSE_READ_OWN, Permission.EXPENSE_SUBMIT, Permission.EXPENSE_TYPE_READ,
      Permission.LOCATION_READ, Permission.INVENTORY_READ, Permission.INVENTORY_WRITE,
      Permission.INVENTORY_EVENT_WRITE, Permission.INVENTORY_EXPORT,
      Permission.USER_READ, Permission.PAYROLL_READ, Permission.PAYROLL_ADVANCE_REVIEW,
      Permission.REPORT_READ, Permission.NOTIFICATION_READ, Permission.DOCUMENT_READ,
      Permission.DOCUMENT_READ_ALL),
  MANAGER(
      Permission.TRUCK_READ, Permission.TRUCK_ASSIGN, Permission.ROUTE_READ,
      Permission.LOCATION_READ, Permission.LOCATION_WRITE,
      Permission.SCHEDULE_READ, Permission.SCHEDULE_READ_OWN, Permission.SCHEDULE_CREATE,
      Permission.SCHEDULE_APPROVE, Permission.SCHEDULE_SALARY_WRITE, Permission.DOCUMENT_UPLOAD,
      Permission.EXPENSE_READ, Permission.EXPENSE_READ_OWN, Permission.EXPENSE_APPROVE,
      Permission.EXPENSE_TYPE_READ, Permission.INVENTORY_READ, Permission.INVENTORY_WRITE,
      Permission.INVENTORY_EXPORT, Permission.USER_READ, Permission.PAYROLL_READ,
      Permission.USER_SALARY_READ, Permission.USER_SALARY_WRITE,
      Permission.REPORT_READ, Permission.NOTIFICATION_READ,
      Permission.DOCUMENT_READ, Permission.DOCUMENT_READ_ALL),
  DRIVER(
      Permission.TRUCK_READ, Permission.TRUCK_READ_OWN, Permission.TRUCK_ASSIGN,
      Permission.TRUCK_MAINTAIN, Permission.ROUTE_READ, Permission.SCHEDULE_READ_OWN,
      Permission.SCHEDULE_START,
      Permission.SCHEDULE_END, Permission.EXPENSE_READ_OWN, Permission.EXPENSE_CREATE,
      Permission.EXPENSE_TYPE_READ, Permission.INVENTORY_READ,
      Permission.DOCUMENT_READ, Permission.PAYROLL_ADVANCE_SUBMIT, Permission.PAYROLL_ADVANCE_READ_OWN);

  private final Set<Permission> permissions;

  Role(Permission... permissions) {
    this.permissions = Set.of(permissions);
  }

  public Set<Permission> permissions() {
    return permissions;
  }

  public boolean hasPermission(Permission permission) {
    return permissions.contains(permission);
  }
}
