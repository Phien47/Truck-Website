package org.example.homework_truckweb.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
  BAD_REQUEST(HttpStatus.BAD_REQUEST, "BAD_REQUEST"),
  NOT_ENOUGH_QUANTITY(HttpStatus.BAD_REQUEST, "NOT_ENOUGH_QUANTITY"),
  VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR"),
  RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND"),
  UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED"),
  FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN"),
  SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE"),
  INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR");

  private final HttpStatus status;
  private final String code;

  ErrorCode(HttpStatus status, String code) {
    this.status = status;
    this.code = code;
  }

  public HttpStatus getStatus() {
    return status;
  }

  public String getCode() {
    return code;
  }
}
