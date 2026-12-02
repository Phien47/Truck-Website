package org.example.homework_truckweb.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.example.homework_truckweb.domain.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider {
  public record IssuedToken(String token, String tokenId, Instant issuedAt, Instant expiresAt) {}

  public record TokenClaims(String username, String tokenId, Instant expiresAt) {}

  private final SecretKey key;
  private final Duration expiration;

  public JwtTokenProvider(
      @Value("${app.jwt.secret}") String secret,
      @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
    if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
      throw new IllegalArgumentException("app.jwt.secret must be at least 32 bytes");
    }
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.expiration = Duration.ofMinutes(expirationMinutes);
  }

  public IssuedToken createToken(AppUser user) {
    Instant issuedAt = Instant.now();
    Instant expiresAt = issuedAt.plus(expiration);
    String tokenId = UUID.randomUUID().toString();
    String token =
        Jwts.builder()
            .id(tokenId)
            .subject(user.getUsername())
            .claim("role", user.getRole().name())
            .issuedAt(Date.from(issuedAt))
            .expiration(Date.from(expiresAt))
            .signWith(key)
            .compact();
    return new IssuedToken(token, tokenId, issuedAt, expiresAt);
  }

  public Optional<TokenClaims> parse(String token) {
    try {
      Claims claims = parseSigned(token).getPayload();
      return Optional.of(
          new TokenClaims(claims.getSubject(), claims.getId(), claims.getExpiration().toInstant()));
    } catch (JwtException | IllegalArgumentException exception) {
      return Optional.empty();
    }
  }

  private Jws<Claims> parseSigned(String token) {
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
  }
}
