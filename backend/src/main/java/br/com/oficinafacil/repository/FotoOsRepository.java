package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.FotoOs;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FotoOsRepository extends JpaRepository<FotoOs, UUID> {

    List<FotoOs> findByOsIdOrderByIdAsc(UUID osId);

    long countByOsId(UUID osId);
}