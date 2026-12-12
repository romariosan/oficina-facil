package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.Assinatura;
import br.com.oficinafacil.domain.MetodoPagamento;
import br.com.oficinafacil.domain.StatusAssinatura;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AssinaturaRepository extends JpaRepository<Assinatura, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Assinatura a where a.gatewayTransactionId = :tx")
    Optional<Assinatura> lockByGatewayTransactionId(@Param("tx") String tx);

    Optional<Assinatura> findByGatewayTransactionId(String gatewayTransactionId);

    Optional<Assinatura> findByIdAndOficinaId(UUID id, UUID oficinaId);

    Optional<Assinatura> findFirstByOficinaIdAndMetodoPagamentoAndStatusOrderByCriadoEmDesc(
            UUID oficinaId, MetodoPagamento metodo, StatusAssinatura status);
}
