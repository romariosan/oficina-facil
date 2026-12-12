package br.com.oficinafacil.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "veiculo")
@Getter
@Setter
public class Veiculo {

    @Id
    private UUID id;

    @Column(name = "oficina_id", nullable = false)
    private UUID oficinaId;

    @Column(name = "cliente_id", nullable = false)
    private UUID clienteId;

    @Column(nullable = false, length = 8)
    private String placa;

    @Column(length = 120)
    private String modelo;

    @Column(name = "km_atual")
    private Long kmAtual;
}