package com.planoacao.repository;

import com.planoacao.domain.entity.PlanoAnual;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlanoAnualRepository extends JpaRepository<PlanoAnual, UUID> {
    Optional<PlanoAnual> findByAno(Integer ano);
    boolean existsByAno(Integer ano);
}
