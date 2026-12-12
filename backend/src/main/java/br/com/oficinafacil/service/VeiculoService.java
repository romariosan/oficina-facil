package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.common.PlacaUtil;
import br.com.oficinafacil.domain.Cliente;
import br.com.oficinafacil.domain.OrdemServico;
import br.com.oficinafacil.domain.Veiculo;
import br.com.oficinafacil.repository.ClienteRepository;
import br.com.oficinafacil.repository.OrdemServicoRepository;
import br.com.oficinafacil.repository.VeiculoRepository;
import br.com.oficinafacil.web.dto.OsDtos;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class VeiculoService {

    private final VeiculoRepository veiculoRepository;
    private final ClienteRepository clienteRepository;
    private final OrdemServicoRepository ordemServicoRepository;
    private final OrdemServicoMapper mapper;

    public VeiculoService(
            VeiculoRepository veiculoRepository,
            ClienteRepository clienteRepository,
            OrdemServicoRepository ordemServicoRepository,
            OrdemServicoMapper mapper) {
        this.veiculoRepository = veiculoRepository;
        this.clienteRepository = clienteRepository;
        this.ordemServicoRepository = ordemServicoRepository;
        this.mapper = mapper;
    }

    public OsDtos.VeiculoPlacaResponse buscarPorPlaca(UUID oficinaId, String placaRaw) {
        String placa = PlacaUtil.normalizar(placaRaw);
        if (!PlacaUtil.valida(placa)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Placa inválida.");
        }
        Veiculo veiculo = veiculoRepository.findByOficinaIdAndPlacaIgnoreCase(oficinaId, placa)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Veículo não encontrado."));
        Cliente cliente = clienteRepository.findByIdAndOficinaId(veiculo.getClienteId(), oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
        List<OsDtos.OsResumoResponse> historico = ordemServicoRepository.findByOficinaIdOrderByCriadoEmDesc(oficinaId).stream()
                .filter(os -> os.getVeiculoId().equals(veiculo.getId()))
                .sorted(Comparator.comparing(OrdemServico::getCriadoEm).reversed())
                .limit(5)
                .map(os -> mapper.toResumo(os, veiculo, cliente))
                .toList();
        return new OsDtos.VeiculoPlacaResponse(
                veiculo.getId().toString(),
                veiculo.getPlaca(),
                veiculo.getModelo(),
                veiculo.getKmAtual(),
                cliente.getId().toString(),
                cliente.getNome(),
                cliente.getWhatsapp(),
                historico);
    }
}