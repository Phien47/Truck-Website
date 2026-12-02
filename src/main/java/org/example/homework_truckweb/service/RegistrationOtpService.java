package org.example.homework_truckweb.service;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.example.homework_truckweb.exception.AppException;
import org.example.homework_truckweb.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class RegistrationOtpService {
  private static final Logger log = LoggerFactory.getLogger(RegistrationOtpService.class);
  private static final Duration RESEND_DELAY = Duration.ofSeconds(60);
  private static final int MAX_ATTEMPTS = 5;

  private final JavaMailSender mailSender;
  private final String senderAddress;
  private final boolean smtpCredentialsConfigured;
  private final Duration expiration;
  private final SecureRandom random = new SecureRandom();
  private final Map<String, PendingOtp> pendingOtps = new ConcurrentHashMap<>();

  public RegistrationOtpService(
      JavaMailSender mailSender,
      @Value("${app.mail.from:}") String senderAddress,
      @Value("${spring.mail.password:}") String smtpPassword,
      @Value("${app.mail.otp-expiration-minutes:10}") long expirationMinutes) {
    this.mailSender = mailSender;
    this.senderAddress = senderAddress;
    this.smtpCredentialsConfigured = !senderAddress.isBlank() && !smtpPassword.isBlank();
    this.expiration = Duration.ofMinutes(expirationMinutes);
    if (expirationMinutes < 1) {
      throw new IllegalArgumentException("OTP expiration must be at least one minute");
    }
  }

  public synchronized long send(String rawEmail) {
    String email = normalizeEmail(rawEmail);
    Instant now = Instant.now();
    pendingOtps.forEach(
        (pendingEmail, otp) -> {
          if (!now.isBefore(otp.expiresAt())) pendingOtps.remove(pendingEmail, otp);
        });

    PendingOtp current = pendingOtps.get(email);
    if (current != null && now.isBefore(current.nextSendAt())) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Wait before requesting another verification code");
    }
    if (!smtpCredentialsConfigured) {
      throw new AppException(
          ErrorCode.SERVICE_UNAVAILABLE,
          "Email delivery is not configured; set MAIL_USERNAME and MAIL_APP_PASSWORD");
    }

    String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
    PendingOtp otp = new PendingOtp(code, now.plus(expiration), now.plus(RESEND_DELAY), 0);
    pendingOtps.put(email, otp);

    SimpleMailMessage message = new SimpleMailMessage();
    message.setFrom(senderAddress);
    message.setTo(email);
    message.setSubject("Your Haulwise driver registration code");
    message.setText(
        "Your verification code is "
            + code
            + ". It expires in "
            + expiration.toMinutes()
            + " minutes. If you did not request this code, you can ignore this email.");
    try {
      mailSender.send(message);
    } catch (MailException exception) {
      pendingOtps.remove(email, otp);
      Throwable cause = exception.getCause();
      log.error(
          "SMTP email delivery failed. exceptionType={} causeType={}",
          exception.getClass().getSimpleName(),
          cause == null ? "none" : cause.getClass().getSimpleName());
      throw new AppException(
          ErrorCode.SERVICE_UNAVAILABLE, "Verification email could not be sent");
    }
    return expiration.toMinutes();
  }

  public synchronized void verify(String rawEmail, String code) {
    String email = normalizeEmail(rawEmail);
    PendingOtp otp = pendingOtps.get(email);
    Instant now = Instant.now();
    if (otp == null || !now.isBefore(otp.expiresAt())) {
      pendingOtps.remove(email);
      throw invalidCode();
    }

    boolean matches =
        MessageDigest.isEqual(
            otp.code().getBytes(java.nio.charset.StandardCharsets.UTF_8),
            code.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    if (!matches) {
      int attempts = otp.attempts() + 1;
      if (attempts >= MAX_ATTEMPTS) {
        pendingOtps.remove(email);
      } else {
        pendingOtps.put(
            email, new PendingOtp(otp.code(), otp.expiresAt(), otp.nextSendAt(), attempts));
      }
      throw invalidCode();
    }
    pendingOtps.remove(email);
  }

  private AppException invalidCode() {
    return new AppException(ErrorCode.BAD_REQUEST, "Verification code is invalid or expired");
  }

  private String normalizeEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }

  private record PendingOtp(String code, Instant expiresAt, Instant nextSendAt, int attempts) {}
}
