package br.com.oficinafacil.service;

import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.domain.StatusOs;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.repository.OrdemServicoRepository;
import br.com.oficinafacil.web.dto.OsDtos;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.UUID;

@Service
public class DashboardService {

    private final OficinaRepository oficinaRepository;
    private final OrdemServicoRepository ordemServicoRepository;
    private final PlanoLimiteService planoLimiteService;

    public DashboardService(
            OficinaRepository oficinaRepository,
            OrdemServicoRepository ordemServicoRepository,
            PlanoLimiteService planoLimiteService) {
        this.oficinaRepository = oficinaRepository;
        this.ordemServicoRepository = ordemServicoRepository;
        this.planoLimiteService = planoLimiteService;
    }

    public OsDtos.DashboardResponse montar(UUID oficinaId) {
        Oficina oficina = planoLimiteService.sincronizar(oficinaId);
        YearMonth mes = YearMonth.now(ZoneId.of("America/Sao_Paulo"));
        Instant inicio = mes.atDay(1).atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant();
        Instant fim = mes.plusMonths(1).atDay(1).atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant();
        long osMes = ordemServicoRepository.countByOficinaIdAndCriadoEmBetween(oficinaId, inicio, fim);
        long abertas = ordemServicoRepository.countByOficinaIdAndStatus(oficinaId, StatusOs.ORCAMENTO)
                + ordemServicoRepository.countByOficinaIdAndStatus(oficinaId, StatusOs.APROVADO)
                + ordemServicoRepository.countByOficinaIdAndStatus(oficinaId, StatusOs.EM_SERVICO)
                + ordemServicoRepository.countByOficinaIdAndStatus(oficinaId, StatusOs.CONCLUIDO);
        BigDecimal pendente = ordemServicoRepository.sumValorByOficinaAndStatus(oficinaId, StatusOs.CONCLUIDO);
        LocalDate hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        long retornos = ordemServicoRepository.findRetornosPendentes(oficinaId, hoje).size();
        int limite = PlanoLimiteService.LIMITE_OS_GRATIS_MES;
        boolean gratis = oficina.getPlano() == PlanoOficina.GRATIS;
        int restantes = gratis ? Math.max(0, limite - (int) osMes) : limite;
        BigDecimal faturado = ordemServicoRepository.sumFaturadoNoPeriodo(oficinaId, inicio, fim);
        if (faturado == null) {
            faturado = BigDecimal.ZERO;
        }
        long pagas = ordemServicoRepository.countByOficinaIdAndPagoEmGreaterThanEqualAndPagoEmLessThan(
                oficinaId, inicio, fim);
        BigDecimal ticket = pagas == 0
                ? BigDecimal.ZERO
                : faturado.divide(BigDecimal.valueOf(pagas), 2, RoundingMode.HALF_UP);
        String mesNome = mes.getMonth().getDisplayName(TextStyle.FULL, Locale.of("pt", "BR"));
        mesNome = mesNome.substring(0, 1).toUpperCase(Locale.of("pt", "BR")) + mesNome.substring(1);
        return new OsDtos.DashboardResponse(
                osMes,
                abertas,
                pendente,
                retornos,
                limite,
                restantes,
                oficina.getPlano().name(),
                planoLimiteService.diasParaVencer(oficina),
                mesNome,
                faturado,
                pagas,
                ticket);
    }
}