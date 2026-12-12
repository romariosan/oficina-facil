package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ClienteRepository extends JpaRepository<Cliente, UUID> {

    Optional<Cliente> findByIdAndOficinaId(UUID id, UUID oficinaId);
}