package br.com.oficinafacil.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "ordem_servico")
@Getter
@Setter
public class OrdemServico {

    @Id
    private UUID id;

    @Column(name = "oficina_id", nullable = false)
    private UUID oficinaId;

    @Column(name = "veiculo_id", nullable = false)
    private UUID veiculoId;

    @Column(name = "numero_os", nullable = false)
    private long numeroOs;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOs status = StatusOs.ORCAMENTO;

    @Column(name = "descricao_problema")
    private String descricaoProblema;

    @Column(name = "valor_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal valorTotal = BigDecimal.ZERO;

    @Column(name = "data_retorno_previsto")
    private LocalDate dataRetornoPrevisto;

    @Column(name = "motivo_retorno", length = 255)
    private String motivoRetorno;

    @Column(name = "lembrete_enviado", nullable = false)
    private boolean lembreteEnviado;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    @Column(name = "pago_em")
    private Instant pagoEm;
}