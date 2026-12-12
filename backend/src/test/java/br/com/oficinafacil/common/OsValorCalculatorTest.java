package br.com.oficinafacil.common;

import br.com.oficinafacil.domain.ItemOs;
import br.com.oficinafacil.domain.TipoItemOs;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OsValorCalculatorTest {

    @Test
    void calculaTotalDosItens() {
        ItemOs peca = new ItemOs();
        peca.setId(UUID.randomUUID());
        peca.setTipo(TipoItemOs.PECA);
        peca.setDescricao("Filtro");
        peca.setQuantidade(new BigDecimal("2"));
        peca.setValorUnitario(new BigDecimal("35.50"));

        ItemOs servico = new ItemOs();
        servico.setId(UUID.randomUUID());
        servico.setTipo(TipoItemOs.SERVICO);
        servico.setDescricao("Mão de obra");
        servico.setQuantidade(BigDecimal.ONE);
        servico.setValorUnitario(new BigDecimal("120"));

        assertThat(OsValorCalculator.calcularTotal(List.of(peca, servico)))
                .isEqualByComparingTo(new BigDecimal("191.00"));
    }
}