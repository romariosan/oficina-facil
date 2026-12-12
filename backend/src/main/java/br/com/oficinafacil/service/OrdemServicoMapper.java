package br.com.oficinafacil.service;

import br.com.oficinafacil.common.OsValorCalculator;
import br.com.oficinafacil.domain.Cliente;
import br.com.oficinafacil.domain.FotoOs;
import br.com.oficinafacil.domain.ItemOs;
import br.com.oficinafacil.domain.OrdemServico;
import br.com.oficinafacil.domain.Veiculo;
import br.com.oficinafacil.web.dto.OsDtos;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class OrdemServicoMapper {

    public OsDtos.OsResumoResponse toResumo(OrdemServico os, Veiculo veiculo, Cliente cliente) {
        return new OsDtos.OsResumoResponse(
                os.getId().toString(),
                os.getNumeroOs(),
                os.getStatus(),
                os.getValorTotal(),
                veiculo.getPlaca(),
                veiculo.getModelo(),
                cliente.getNome(),
                cliente.getWhatsapp(),
                os.getCriadoEm(),
                os.getDataRetornoPrevisto(),
                os.isLembreteEnviado());
    }

    public OsDtos.OsDetalheResponse toDetalhe(
            OrdemServico os,
            Veiculo veiculo,
            Cliente cliente,
            List<ItemOs> itens,
            List<FotoOs> fotos) {
        return new OsDtos.OsDetalheResponse(
                os.getId().toString(),
                os.getNumeroOs(),
                os.getStatus(),
                os.getValorTotal(),
                os.getDescricaoProblema(),
                os.getDataRetornoPrevisto(),
                os.getMotivoRetorno(),
                os.isLembreteEnviado(),
                os.getCriadoEm(),
                veiculo.getPlaca(),
                veiculo.getModelo(),
                veiculo.getKmAtual(),
                cliente.getNome(),
                cliente.getWhatsapp(),
                itens.stream().map(this::toItem).toList(),
                fotos.stream()
                        .map(f -> new OsDtos.FotoResponse(f.getId().toString(), f.getUrlImagem(), f.getLegenda()))
                        .toList());
    }

    public OsDtos.ItemResponse toItem(ItemOs item) {
        BigDecimal subtotal = item.getValorUnitario()
                .multiply(item.getQuantidade())
                .setScale(2, RoundingMode.HALF_UP);
        return new OsDtos.ItemResponse(
                item.getId().toString(),
                item.getTipo(),
                item.getDescricao(),
                item.getQuantidade(),
                item.getValorUnitario(),
                subtotal);
    }

    public List<ItemOs> toEntities(java.util.UUID osId, List<OsDtos.ItemRequest> requests) {
        return requests.stream().map(r -> {
            ItemOs item = new ItemOs();
            item.setId(java.util.UUID.randomUUID());
            item.setOsId(osId);
            item.setTipo(r.tipo());
            item.setDescricao(r.descricao().trim());
            item.setQuantidade(r.quantidade());
            item.setValorUnitario(r.valorUnitario());
            return item;
        }).toList();
    }

    public BigDecimal totalItens(List<ItemOs> itens) {
        return OsValorCalculator.calcularTotal(itens);
    }
}