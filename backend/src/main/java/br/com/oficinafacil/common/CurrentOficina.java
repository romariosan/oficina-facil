package br.com.oficinafacil.common;

import br.com.oficinafacil.security.OficinaPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public final class CurrentOficina {

    private CurrentOficina() {}

    public static UUID id() {
        return principal().oficinaId();
    }

    public static OficinaPrincipal principal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof OficinaPrincipal oficina)) {
            throw new AppException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Faça login para continuar.");
        }
        return oficina;
    }
}