package br.com.oficinafacil.common;

import br.com.oficinafacil.domain.ItemOs;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

public final class OsValorCalculator {

    private OsValorCalculator() {}

    public static BigDecimal calcularTotal(Collection<ItemOs> itens) {
        BigDecimal total = BigDecimal.ZERO;
        for (ItemOs item : itens) {
            BigDecimal linha = item.getValorUnitario()
                    .multiply(item.getQuantidade())
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(linha);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}