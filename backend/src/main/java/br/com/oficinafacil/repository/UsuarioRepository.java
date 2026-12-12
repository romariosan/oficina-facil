package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    List<Usuario> findByOficinaIdOrderByCriadoEmAsc(UUID oficinaId);

    long countByOficinaIdAndAtivoTrue(UUID oficinaId);

    Optional<Usuario> findByIdAndOficinaId(UUID id, UUID oficinaId);
}
