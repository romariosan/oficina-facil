package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.domain.MetodoPagamento;
import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.repository.FotoOsRepository;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.repository.OrdemServicoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class PlanoLimiteService {

    public static final int LIMITE_OS_GRATIS_MES = 10;
    public static final String CODIGO_LIMITE = "LIMITE_PLANO_GRATIS";

    private final OficinaRepository oficinaRepository;
    private final OrdemServicoRepository ordemServicoRepository;
    private final FotoOsRepository fotoOsRepository;

    public PlanoLimiteService(
            OficinaRepository oficinaRepository,
            OrdemServicoRepository ordemServicoRepository,
            FotoOsRepository fotoOsRepository) {
        this.oficinaRepository = oficinaRepository;
        this.ordemServicoRepository = ordemServicoRepository;
        this.fotoOsRepository = fotoOsRepository;
    }

    @Transactional
    public Oficina sincronizar(UUID oficinaId) {
        Oficina oficina = oficinaRepository.findById(oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Oficina não encontrada."));
        if (RegrasPlano.expirado(oficina.getPlano(), oficina.getPlanoExpiraEm(), RegrasPlano.agora())) {
            rebaixar(oficina);
            return oficinaRepository.save(oficina);
        }
        return oficina;
    }

    @Transactional
    public int rebaixarExpiradas() {
        LocalDateTime limite = RegrasPlano.agora().minusDays(RegrasPlano.CARENCIA_DIAS);
        var vencidas = oficinaRepository.findByPlanoNotAndPlanoExpiraEmBefore(PlanoOficina.GRATIS, limite);
        vencidas.forEach(this::rebaixar);
        oficinaRepository.saveAll(vencidas);
        return vencidas.size();
    }

    public void validarCriacaoOs(UUID oficinaId) {
        Oficina oficina = sincronizar(oficinaId);
        if (oficina.getPlano() != PlanoOficina.GRATIS) {
            return;
        }
        YearMonth mes = YearMonth.now(RegrasPlano.ZONA);
        Instant inicio = mes.atDay(1).atStartOfDay(RegrasPlano.ZONA).toInstant();
        Instant fim = mes.plusMonths(1).atDay(1).atStartOfDay(RegrasPlano.ZONA).toInstant();
        long criadas = ordemServicoRepository.countByOficinaIdAndCriadoEmBetween(oficinaId, inicio, fim);
        if (criadas >= LIMITE_OS_GRATIS_MES) {
            throw new AppException(
                    HttpStatus.PAYMENT_REQUIRED,
                    CODIGO_LIMITE,
                    "Você atingiu 10 OS no plano Grátis deste mês. Assine o Pro por R$ 49,90/mês para continuar.");
        }
    }

    public void exigirFoto(UUID oficinaId, UUID osId) {
        Oficina oficina = sincronizar(oficinaId);
        Integer limite = RegrasPlano.limiteFotos(oficina);
        if (limite != null && fotoOsRepository.countByOsId(osId) >= limite) {
            throw new AppException(HttpStatus.PAYMENT_REQUIRED, RegrasPlano.RECURSO_PRO,
                    "No plano grátis cabem 2 fotos por OS. O Pro libera fotos ilimitadas.");
        }
    }

    public void exigirRetornos(UUID oficinaId) {
        Oficina oficina = sincronizar(oficinaId);
        if (!RegrasPlano.retornosLiberados(oficina.getPlano())) {
            throw new AppException(HttpStatus.PAYMENT_REQUIRED, RegrasPlano.RECURSO_PRO,
                    "Os retornos preventivos fazem parte do Plano Pro.");
        }
    }

    public void exigirLogoNoPdf(UUID oficinaId) {
        Oficina oficina = sincronizar(oficinaId);
        if (oficina.getPlano() == PlanoOficina.GRATIS) {
            throw new AppException(HttpStatus.PAYMENT_REQUIRED, RegrasPlano.RECURSO_PRO,
                    "A logomarca no PDF faz parte do Plano Pro.");
        }
    }

    public Integer diasParaVencer(Oficina oficina) {
        if (oficina.getPlano() == PlanoOficina.GRATIS
                || oficina.getMetodoAssinaturaAtiva() != MetodoPagamento.PIX
                || oficina.getPlanoExpiraEm() == null) {
            return null;
        }
        long dias = ChronoUnit.DAYS.between(LocalDate.now(RegrasPlano.ZONA), oficina.getPlanoExpiraEm().toLocalDate());
        if (dias > 3) {
            return null;
        }
        return (int) dias;
    }

    private void rebaixar(Oficina oficina) {
        oficina.setPlano(PlanoOficina.GRATIS);
        oficina.setMetodoAssinaturaAtiva(null);
        RegrasPlano.aplicarLimites(oficina);
    }
}
