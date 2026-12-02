package org.example.homework_truckweb.repository;

import java.util.Optional;
import java.util.UUID;
import org.example.homework_truckweb.domain.Goods;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GoodsRepository extends JpaRepository<Goods, UUID> {
  Optional<Goods> findByNameIgnoreCase(String name);
  Optional<Goods> findByGoodCodeIgnoreCase(String goodCode);
}
