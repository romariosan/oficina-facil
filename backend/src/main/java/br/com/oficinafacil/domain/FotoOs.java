package br.com.oficinafacil.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "foto_os")
@Getter
@Setter
public class FotoOs {

    @Id
    private UUID id;

    @Column(name = "os_id", nullable = false)
    private UUID osId;

    @Column(name = "url_imagem", nullable = false, length = 500)
    private String urlImagem;

    @Column(length = 255)
    private String legenda;
}