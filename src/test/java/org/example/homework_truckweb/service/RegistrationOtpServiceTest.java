package org.example.homework_truckweb.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.example.homework_truckweb.exception.AppException;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class RegistrationOtpServiceTest {
  private final JavaMailSender mailSender = mock(JavaMailSender.class);
  private final RegistrationOtpService service =
      new RegistrationOtpService(mailSender, "noreply@example.com", "test-app-password", 10);

  @Test
  void rejectsSendingWhenSmtpPasswordIsNotConfigured() {
    RegistrationOtpService unconfigured =
        new RegistrationOtpService(mailSender, "sender@example.com", "", 10);

    assertThrows(AppException.class, () -> unconfigured.send("driver@example.com"));
  }

  @Test
  void sendsSixDigitCodeAndConsumesItAfterVerification() {
    service.send("Driver@Example.com");
    var message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
    verify(mailSender).send(message.capture());

    assertEquals("driver@example.com", message.getValue().getTo()[0]);
    String code = message.getValue().getText().replaceAll("(?s).*code is (\\d{6})\\..*", "$1");
    assertTrue(code.matches("\\d{6}"));
    service.verify("driver@example.com", code);
    assertThrows(AppException.class, () -> service.verify("driver@example.com", code));
  }

  @Test
  void removesCodeAfterTooManyIncorrectAttempts() {
    service.send("driver@example.com");
    verify(mailSender).send(any(SimpleMailMessage.class));

    for (int attempt = 0; attempt < 5; attempt++) {
      assertThrows(AppException.class, () -> service.verify("driver@example.com", "000000"));
    }
    assertThrows(AppException.class, () -> service.verify("driver@example.com", "000000"));
  }
}
