package org.example.homework_truckweb.config;

import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@Configuration
public class GoogleTokenConfig {
  private static final Set<String> GOOGLE_ISSUERS =
      Set.of("accounts.google.com", "https://accounts.google.com");

  @Bean
  JwtDecoder googleJwtDecoder(@Value("${app.google.client-id}") String clientId) {
    NimbusJwtDecoder decoder =
        NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
    OAuth2TokenValidator<Jwt> googleClaimsValidator =
        jwt -> {
          boolean validIssuer =
              jwt.getIssuer() != null && GOOGLE_ISSUERS.contains(jwt.getIssuer().toString());
          boolean validAudience =
              jwt.getAudience().contains(clientId)
                  && (jwt.getAudience().size() == 1
                      || clientId.equals(jwt.getClaimAsString("azp")));
          if (clientId.isBlank() || !validIssuer || !validAudience) {
            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "Invalid Google ID token", null));
          }
          return OAuth2TokenValidatorResult.success();
        };
    decoder.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefault(), googleClaimsValidator));
    return decoder;
  }
}
