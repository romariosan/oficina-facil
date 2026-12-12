package br.com.oficinafacil.security;

import br.com.oficinafacil.service.PlanoLimiteService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class PlanoExpiracaoFilter extends OncePerRequestFilter {

    private final PlanoLimiteService planoLimiteService;

    public PlanoExpiracaoFilter(PlanoLimiteService planoLimiteService) {
        this.planoLimiteService = planoLimiteService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/api/webhooks")
                || path.startsWith("/api/auth")
                || path.startsWith("/api/media")
                || path.startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof OficinaPrincipal principal) {
            planoLimiteService.sincronizar(principal.oficinaId());
        }
        filterChain.doFilter(request, response);
    }
}
