package org.example.homework_truckweb.repository;

import java.util.*;
import org.example.homework_truckweb.domain.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, UUID> {
  Optional<AppUser> findByUsername(String username);

  Optional<AppUser> findByEmailIgnoreCase(String email);

  boolean existsByUsername(String username);

  boolean existsByEmailIgnoreCase(String email);

  boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
}
