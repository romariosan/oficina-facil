package br.com.oficinafacil.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "oficina")
@Getter
@Setter
public class Oficina {

    @Id
    private UUID id;

    @Column(nullable = false, length = 160)
    private String nome;

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Column(name = "telefone_whatsapp", length = 20)
    private String telefoneWhatsapp;

    @Column(length = 120)
    private String cidade;

    @Column(name = "chave_pix", length = 255)
    private String chavePix;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlanoOficina plano = PlanoOficina.GRATIS;

    @Column(name = "plano_expira_em")
    private LocalDateTime planoExpiraEm;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_assinatura_ativa", length = 20)
    private MetodoPagamento metodoAssinaturaAtiva;

    @Column(name = "google_play_purchase_token", columnDefinition = "text")
    private String googlePlayPurchaseToken;

    @Column(name = "limite_usuarios", nullable = false)
    private Integer limiteUsuarios = 1;

    @Column(name = "limite_fotos_por_os")
    private Integer limiteFotosPorOs = 2;

    @Column(name = "ultimo_numero_os", nullable = false)
    private long ultimoNumeroOs;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    @Version
    private long version;
}