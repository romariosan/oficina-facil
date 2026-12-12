package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.Veiculo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VeiculoRepository extends JpaRepository<Veiculo, UUID> {

    Optional<Veiculo> findByOficinaIdAndPlacaIgnoreCase(UUID oficinaId, String placa);

    Optional<Veiculo> findByIdAndOficinaId(UUID id, UUID oficinaId);

    boolean existsByOficinaIdAndPlacaIgnoreCase(UUID oficinaId, String placa);
}