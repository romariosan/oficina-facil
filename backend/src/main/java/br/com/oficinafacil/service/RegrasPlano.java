package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.domain.Ciclo;
import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.PlanoOficina;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

public final class RegrasPlano {

    public static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    public static final int CARENCIA_DIAS = 3;
    public static final String RECURSO_PRO = "RECURSO_EXCLUSIVO_PRO";

    private RegrasPlano() {
    }

    public static LocalDateTime agora() {
        return LocalDateTime.now(ZONA);
    }

    public static boolean expirado(PlanoOficina plano, LocalDateTime expiraEm, LocalDateTime agora) {
        if (plano == null || plano == PlanoOficina.GRATIS || expiraEm == null) {
            return false;
        }
        return agora.isAfter(expiraEm.plusDays(CARENCIA_DIAS));
    }

    public static int dias(Ciclo ciclo) {
        return ciclo == Ciclo.ANUAL ? 365 : 30;
    }

    public static BigDecimal preco(PlanoOficina plano, Ciclo ciclo) {
        if (plano == PlanoOficina.PRO && ciclo == Ciclo.MENSAL) {
            return new BigDecimal("49.90");
        }
        if (plano == PlanoOficina.PRO && ciclo == Ciclo.ANUAL) {
            return new BigDecimal("499.00");
        }
        if (plano == PlanoOficina.EQUIPE && ciclo == Ciclo.MENSAL) {
            return new BigDecimal("89.90");
        }
        if (plano == PlanoOficina.EQUIPE && ciclo == Ciclo.ANUAL) {
            return new BigDecimal("899.00");
        }
        throw new AppException(HttpStatus.BAD_REQUEST, "PLANO_INVALIDO", "Escolha o Plano Pro ou o Plano Equipe.");
    }

    public static void aplicarLimites(Oficina oficina) {
        switch (oficina.getPlano()) {
            case PRO -> {
                oficina.setLimiteUsuarios(1);
                oficina.setLimiteFotosPorOs(null);
            }
            case EQUIPE -> {
                oficina.setLimiteUsuarios(5);
                oficina.setLimiteFotosPorOs(null);
            }
            default -> {
                oficina.setLimiteUsuarios(1);
                oficina.setLimiteFotosPorOs(2);
            }
        }
    }

    public static boolean retornosLiberados(PlanoOficina plano) {
        return plano == PlanoOficina.PRO || plano == PlanoOficina.EQUIPE;
    }

    public static Integer limiteFotos(Oficina oficina) {
        if (oficina.getPlano() != PlanoOficina.GRATIS) {
            return null;
        }
        return oficina.getLimiteFotosPorOs() == null ? 2 : oficina.getLimiteFotosPorOs();
    }

    public static String produto(PlanoOficina plano, Ciclo ciclo) {
        String nome = plano == PlanoOficina.EQUIPE ? "equipe" : "pro";
        String periodo = ciclo == Ciclo.ANUAL ? "anual" : "mensal";
        return "oficina_" + nome + "_" + periodo;
    }

    public static PlanoOficina planoDoProduto(String productId) {
        if (productId == null) {
            return null;
        }
        String id = productId.toLowerCase();
        if (id.contains("equipe")) {
            return PlanoOficina.EQUIPE;
        }
        if (id.contains("pro")) {
            return PlanoOficina.PRO;
        }
        return null;
    }

    public static Ciclo cicloDoProduto(String productId) {
        if (productId == null) {
            return null;
        }
        return productId.toLowerCase().contains("anual") ? Ciclo.ANUAL : Ciclo.MENSAL;
    }
}
