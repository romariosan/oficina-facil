package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.repository.FotoOsRepository;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.repository.OrdemServicoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanoLimiteServiceTest {

    @Mock
    OficinaRepository oficinaRepository;

    @Mock
    OrdemServicoRepository ordemServicoRepository;

    @Mock
    FotoOsRepository fotoOsRepository;

    @InjectMocks
    PlanoLimiteService planoLimiteService;

    @Test
    void gratisPermiteAteDezOsNoMes() {
        UUID oficinaId = UUID.randomUUID();
        Oficina oficina = new Oficina();
        oficina.setId(oficinaId);
        oficina.setPlano(PlanoOficina.GRATIS);
        when(oficinaRepository.findById(oficinaId)).thenReturn(Optional.of(oficina));
        when(ordemServicoRepository.countByOficinaIdAndCriadoEmBetween(eq(oficinaId), any(), any())).thenReturn(9L);

        assertThatCode(() -> planoLimiteService.validarCriacaoOs(oficinaId)).doesNotThrowAnyException();
    }

    @Test
    void gratisBloqueiaNaUndecimaOs() {
        UUID oficinaId = UUID.randomUUID();
        Oficina oficina = new Oficina();
        oficina.setId(oficinaId);
        oficina.setPlano(PlanoOficina.GRATIS);
        when(oficinaRepository.findById(oficinaId)).thenReturn(Optional.of(oficina));
        when(ordemServicoRepository.countByOficinaIdAndCriadoEmBetween(eq(oficinaId), any(), any())).thenReturn(10L);

        assertThatThrownBy(() -> planoLimiteService.validarCriacaoOs(oficinaId))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException app = (AppException) ex;
                    assert app.getStatus() == HttpStatus.PAYMENT_REQUIRED;
                    assert PlanoLimiteService.CODIGO_LIMITE.equals(app.getCodigo());
                });
    }

    @Test
    void proEhIlimitado() {
        UUID oficinaId = UUID.randomUUID();
        Oficina oficina = new Oficina();
        oficina.setId(oficinaId);
        oficina.setPlano(PlanoOficina.PRO);
        when(oficinaRepository.findById(oficinaId)).thenReturn(Optional.of(oficina));

        assertThatCode(() -> planoLimiteService.validarCriacaoOs(oficinaId)).doesNotThrowAnyException();
    }

    @Test
    void equipeEhIlimitado() {
        UUID oficinaId = UUID.randomUUID();
        Oficina oficina = new Oficina();
        oficina.setId(oficinaId);
        oficina.setPlano(PlanoOficina.EQUIPE);
        when(oficinaRepository.findById(oficinaId)).thenReturn(Optional.of(oficina));

        assertThatCode(() -> planoLimiteService.validarCriacaoOs(oficinaId)).doesNotThrowAnyException();
    }

    @Test
    void gratisBloqueiaTerceiraFotoERetornos() {
        UUID oficinaId = UUID.randomUUID();
        UUID osId = UUID.randomUUID();
        Oficina oficina = new Oficina();
        oficina.setId(oficinaId);
        oficina.setPlano(PlanoOficina.GRATIS);
        oficina.setLimiteFotosPorOs(2);
        when(oficinaRepository.findById(oficinaId)).thenReturn(Optional.of(oficina));
        when(fotoOsRepository.countByOsId(osId)).thenReturn(2L);

        assertThatThrownBy(() -> planoLimiteService.exigirFoto(oficinaId, osId))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getCodigo())
                .isEqualTo(RegrasPlano.RECURSO_PRO);
        assertThatThrownBy(() -> planoLimiteService.exigirRetornos(oficinaId))
                .isInstanceOf(AppException.class);
    }
}