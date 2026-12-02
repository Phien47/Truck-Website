package org.example.homework_truckweb.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.example.homework_truckweb.domain.AppUser;
import org.example.homework_truckweb.domain.Permission;
import org.example.homework_truckweb.domain.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public record AuthenticatedUser(UUID userId, String username, Role role, boolean enabled)
    implements UserDetails {
  public static AuthenticatedUser from(AppUser user) {
    return new AuthenticatedUser(
        user.getId(), user.getUsername(), user.getRole(), user.isEnabled());
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    List<GrantedAuthority> authorities = new ArrayList<>();
    authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
    role.permissions().stream()
        .map(Permission::name)
        .map(SimpleGrantedAuthority::new)
        .forEach(authorities::add);
    return List.copyOf(authorities);
  }

  @Override
  public String getPassword() {
    return "";
  }

  @Override
  public String getUsername() {
    return username;
  }

  @Override
  public boolean isAccountNonExpired() {
    return UserDetails.super.isAccountNonExpired();
  }

  @Override
  public boolean isAccountNonLocked() {
    return UserDetails.super.isAccountNonLocked();
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return UserDetails.super.isCredentialsNonExpired();
  }

  @Override
  public boolean isEnabled() {
    return enabled;
  }
}
