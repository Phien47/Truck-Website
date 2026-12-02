package org.example.homework_truckweb.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

class GlobalExceptionHandlerTest {
  @Test
  void missingMultipartFileIsReportedAsBadRequest() {
    GlobalExceptionHandler handler = new GlobalExceptionHandler();
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/documents/schedules/123");

    var response =
        handler.handleMissingPart(new MissingServletRequestPartException("file"), request);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals("Required multipart part 'file' is missing", response.getBody().message());
  }
}
