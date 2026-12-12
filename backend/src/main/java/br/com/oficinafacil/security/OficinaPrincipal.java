package br.com.oficinafacil.security;

import java.util.UUID;

public record OficinaPrincipal(UUID oficinaId, String email, String nome) {}