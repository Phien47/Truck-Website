package org.example.homework_truckweb.api;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import java.util.Map;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@ControllerAdvice
public class EnumLocalizationResponseAdvice implements ResponseBodyAdvice<Object> {
  private static final Map<String, String> ENUM_LABEL_PREFIXES =
      Map.of("status", "enum.status.", "role", "enum.role.", "direction", "enum.direction.");

  private final ObjectMapper objectMapper;
  private final MessageSource messages;

  public EnumLocalizationResponseAdvice(ObjectMapper objectMapper, MessageSource messages) {
    this.objectMapper = objectMapper;
    this.messages = messages;
  }

  @Override
  public boolean supports(
      MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
    return true;
  }

  @Override
  public Object beforeBodyWrite(
      Object body,
      MethodParameter returnType,
      MediaType selectedContentType,
      Class<? extends HttpMessageConverter<?>> selectedConverterType,
      ServerHttpRequest request,
      ServerHttpResponse response) {
    if (body == null
        || selectedContentType == null
        || !MediaType.APPLICATION_JSON.isCompatibleWith(selectedContentType)) {
      return body;
    }

    JsonNode translatedBody = objectMapper.valueToTree(body);
    addEnumLabels(translatedBody);
    return translatedBody;
  }

  private void addEnumLabels(JsonNode node) {
    if (node.isObject()) {
      ObjectNode object = (ObjectNode) node;
      ENUM_LABEL_PREFIXES.forEach(
          (field, prefix) -> {
            JsonNode value = object.get(field);
            if (value != null && value.isTextual()) {
              String code = value.textValue();
              String messageKey = prefix + code;
              if (messages.getMessage(
                      messageKey, null, null, LocaleContextHolder.getLocale())
                  != null) {
                object.put(
                    field + "Label",
                    messages.getMessage(messageKey, null, LocaleContextHolder.getLocale()));
              }
            }
          });
      object.forEach(this::addEnumLabels);
    } else if (node.isArray()) {
      node.forEach(this::addEnumLabels);
    }
  }
}
