package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.Oficina;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.oficinafacil.domain.PlanoOficina;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OficinaRepository extends JpaRepository<Oficina, UUID> {

    Optional<Oficina> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Oficina> findFirstByTelefoneWhatsappIn(java.util.Collection<String> telefones);

    boolean existsByTelefoneWhatsappIn(java.util.Collection<String> telefones);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Oficina o where o.id = :id")
    Optional<Oficina> findByIdForUpdate(@Param("id") UUID id);

    Optional<Oficina> findByGooglePlayPurchaseToken(String googlePlayPurchaseToken);

    List<Oficina> findByPlanoNotAndPlanoExpiraEmBefore(PlanoOficina plano, LocalDateTime limite);
}