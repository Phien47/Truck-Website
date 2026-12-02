package org.example.homework_truckweb;

import java.math.BigDecimal;
import java.util.UUID;
import org.example.homework_truckweb.api.dto.TruckRequest;
import org.example.homework_truckweb.config.SecurityConfig;
import org.example.homework_truckweb.domain.TruckStatus;
import org.example.homework_truckweb.repository.QueryDslReadRepository;
import org.example.homework_truckweb.service.TruckService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.cors.CorsConfiguration;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class HomeworkTruckwebApplicationTests {
  @Autowired private TruckService trucks;
  @Autowired private QueryDslReadRepository readRepository;

  @Test
  void contextLoads() {}

  @Test
  void inventoryTransactionsLoadWithOptionalScheduleAndRoute() {
    var transactions = readRepository.inventory(null, PageRequest.of(0, 10));

    assertNotNull(transactions);
  }

  @Test
  void corsConfigurationAllowsLocalFrontendPostPreflight() {
    CorsConfiguration configuration =
        new SecurityConfig()
            .corsConfigurationSource("http://localhost:5173")
            .getCorsConfiguration(new MockHttpServletRequest());
    assertEquals(
        "http://localhost:5173", configuration.checkOrigin("http://localhost:5173"));
    assertTrue(configuration.checkHttpMethod(HttpMethod.POST) != null);
    assertTrue(configuration.checkHeaders(java.util.List.of("content-type")) != null);
    assertTrue(configuration.getAllowCredentials());
  }

  @Test
  @Transactional
  void truckIdIsGeneratedWhenCreatingTruckWithoutAssignedDriver() {
    String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
    var created =
        trucks.create(
            new TruckRequest("TRUCK-" + suffix, BigDecimal.ONE, TruckStatus.AVAILABLE, null));

    assertNotNull(created.id());
    assertNull(created.driverId());
  }
}
