package br.com.oficinafacil.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cliente")
@Getter
@Setter
public class Cliente {

    @Id
    private UUID id;

    @Column(name = "oficina_id", nullable = false)
    private UUID oficinaId;

    @Column(nullable = false, length = 160)
    private String nome;

    @Column(nullable = false, length = 20)
    private String whatsapp;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();
}