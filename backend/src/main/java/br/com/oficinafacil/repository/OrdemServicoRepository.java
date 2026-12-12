package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.OrdemServico;
import br.com.oficinafacil.domain.StatusOs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrdemServicoRepository extends JpaRepository<OrdemServico, UUID> {

    Optional<OrdemServico> findByIdAndOficinaId(UUID id, UUID oficinaId);

    List<OrdemServico> findByOficinaIdOrderByCriadoEmDesc(UUID oficinaId);

    @Query("""
            select o from OrdemServico o, Veiculo v, Cliente c
            where o.oficinaId = :oficinaId
              and v.id = o.veiculoId
              and c.id = v.clienteId
              and (
                lower(c.nome) like lower(concat('%', :termo, '%'))
                or upper(replace(v.placa, '-', '')) like concat('%', :placa, '%')
                or cast(o.numeroOs as string) like concat('%', :termo, '%')
              )
            order by o.criadoEm desc
            """)
    List<OrdemServico> buscar(
            @Param("oficinaId") UUID oficinaId,
            @Param("termo") String termo,
            @Param("placa") String placa);

    long countByOficinaIdAndCriadoEmBetween(UUID oficinaId, Instant inicio, Instant fim);

    @Query("""
            select o from OrdemServico o
            where o.oficinaId = :oficinaId
              and o.dataRetornoPrevisto is not null
              and o.dataRetornoPrevisto <= :hoje
            order by o.dataRetornoPrevisto asc
            """)
    List<OrdemServico> findRetornosPendentes(
            @Param("oficinaId") UUID oficinaId,
            @Param("hoje") LocalDate hoje);

    long countByOficinaIdAndStatus(UUID oficinaId, StatusOs status);

    @Query("""
            select coalesce(sum(o.valorTotal), 0) from OrdemServico o
            where o.oficinaId = :oficinaId and o.status = :status
            """)
    java.math.BigDecimal sumValorByOficinaAndStatus(
            @Param("oficinaId") UUID oficinaId,
            @Param("status") StatusOs status);

    @Query("""
            select coalesce(sum(o.valorTotal), 0) from OrdemServico o
            where o.oficinaId = :oficinaId
              and o.pagoEm is not null
              and o.pagoEm >= :inicio
              and o.pagoEm < :fim
            """)
    java.math.BigDecimal sumFaturadoNoPeriodo(
            @Param("oficinaId") UUID oficinaId,
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim);

    long countByOficinaIdAndPagoEmGreaterThanEqualAndPagoEmLessThan(UUID oficinaId, Instant inicio, Instant fim);
}