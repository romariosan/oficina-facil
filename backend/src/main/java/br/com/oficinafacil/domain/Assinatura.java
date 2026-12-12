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
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "assinatura")
@Getter
@Setter
public class Assinatura {

    @Id
    private UUID id;

    @Column(name = "oficina_id", nullable = false)
    private UUID oficinaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "plano_contratado", nullable = false, length = 20)
    private PlanoOficina planoContratado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Ciclo ciclo;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pagamento", nullable = false, length = 20)
    private MetodoPagamento metodoPagamento;

    @Column(name = "gateway_transaction_id", nullable = false, unique = true, length = 150)
    private String gatewayTransactionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAssinatura status;

    @Column(name = "qr_code_base64", columnDefinition = "text")
    private String qrCodeBase64;

    @Column(name = "pix_copia_cola", columnDefinition = "text")
    private String pixCopiaCola;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "pago_em")
    private LocalDateTime pagoEm;
}
