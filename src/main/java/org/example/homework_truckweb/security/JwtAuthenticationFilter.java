package org.example.homework_truckweb.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.example.homework_truckweb.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
  private final JwtTokenProvider tokenProvider;
  private final UserRepository userRepository;

  public JwtAuthenticationFilter(JwtTokenProvider tokenProvider, UserRepository userRepository) {
    this.tokenProvider = tokenProvider;
    this.userRepository = userRepository;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    authenticate(request);
    filterChain.doFilter(request, response);
  }

  private void authenticate(HttpServletRequest request) {
    String rawToken = resolveToken(request);
    if (rawToken == null) return;
    tokenProvider
        .parse(rawToken)
        .ifPresentOrElse(
            claims -> authorize(claims, request),
            () ->
                log.warn(
                    "JWT authentication rejected: invalid or expired token. path={}",
                    request.getRequestURI()));
  }

  private void authorize(JwtTokenProvider.TokenClaims claims, HttpServletRequest request) {
    userRepository
        .findByUsername(claims.username())
        .filter(user -> user.isEnabled())
        .map(AuthenticatedUser::from)
        .ifPresentOrElse(
            session -> {
              SecurityContextHolder.getContext()
                  .setAuthentication(
                      new UsernamePasswordAuthenticationToken(
                          session, null, session.getAuthorities()));
              log.debug(
                  "JWT authenticated user={} tokenId={} path={}",
                  session.username(),
                  claims.tokenId(),
                  request.getRequestURI());
            },
            () ->
                log.warn(
                    "JWT authorization rejected: user is missing or disabled. user={}, path={}",
                    claims.username(),
                    request.getRequestURI()));
  }

  private String resolveToken(HttpServletRequest request) {
    String header = request.getHeader("Authorization");
    if (header != null && header.startsWith("Bearer ")) return header.substring(7);
    if (request.getCookies() == null) return null;
    for (var cookie : request.getCookies()) {
      if (AuthCookie.NAME.equals(cookie.getName())) return cookie.getValue();
    }
    return null;
  }
}
