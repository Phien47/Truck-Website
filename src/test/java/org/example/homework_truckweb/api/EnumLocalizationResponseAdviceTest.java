package org.example.homework_truckweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;

class EnumLocalizationResponseAdviceTest {
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final StaticMessageSource messages = new StaticMessageSource();
  private final EnumLocalizationResponseAdvice advice =
      new EnumLocalizationResponseAdvice(objectMapper, messages);

  @AfterEach
  void clearLocale() {
    LocaleContextHolder.resetLocaleContext();
  }

  @Test
  void addsVietnameseEnumLabelsWithoutChangingStableEnumCodes() {
    Locale vietnamese = Locale.forLanguageTag("vi");
    messages.addMessage("enum.status.APPROVED", vietnamese, "Đã phê duyệt");
    messages.addMessage("enum.role.DRIVER", vietnamese, "Tài xế");
    messages.addMessage("enum.direction.INBOUND", vietnamese, "Nhập kho");
    LocaleContextHolder.setLocale(vietnamese);

    Object result =
        advice.beforeBodyWrite(
            Map.of(
                "content",
                List.of(
                    Map.of(
                        "status", "APPROVED",
                        "role", "DRIVER",
                        "direction", "INBOUND"))),
            (MethodParameter) null,
            MediaType.APPLICATION_JSON,
            JacksonJsonHttpMessageConverter.class,
            null,
            null);

    JsonNode row = ((JsonNode) result).path("content").get(0);
    assertEquals("APPROVED", row.path("status").asText());
    assertEquals("Đã phê duyệt", row.path("statusLabel").asText());
    assertEquals("Tài xế", row.path("roleLabel").asText());
    assertEquals("Nhập kho", row.path("directionLabel").asText());
  }
}
