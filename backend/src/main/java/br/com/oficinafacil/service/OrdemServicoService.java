package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.common.PlacaUtil;
import br.com.oficinafacil.common.WhatsAppUtil;
import br.com.oficinafacil.domain.Cliente;
import br.com.oficinafacil.domain.ItemOs;
import br.com.oficinafacil.domain.OrdemServico;
import br.com.oficinafacil.domain.StatusOs;
import br.com.oficinafacil.domain.Veiculo;
import br.com.oficinafacil.repository.ClienteRepository;
import br.com.oficinafacil.repository.FotoOsRepository;
import br.com.oficinafacil.repository.ItemOsRepository;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.repository.OrdemServicoRepository;
import br.com.oficinafacil.repository.VeiculoRepository;
import br.com.oficinafacil.web.dto.OsDtos;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OrdemServicoService {

    private final OrdemServicoRepository ordemServicoRepository;
    private final ItemOsRepository itemOsRepository;
    private final FotoOsRepository fotoOsRepository;
    private final VeiculoRepository veiculoRepository;
    private final ClienteRepository clienteRepository;
    private final OficinaRepository oficinaRepository;
    private final PlanoLimiteService planoLimiteService;
    private final OrdemServicoMapper mapper;

    public OrdemServicoService(
            OrdemServicoRepository ordemServicoRepository,
            ItemOsRepository itemOsRepository,
            FotoOsRepository fotoOsRepository,
            VeiculoRepository veiculoRepository,
            ClienteRepository clienteRepository,
            OficinaRepository oficinaRepository,
            PlanoLimiteService planoLimiteService,
            OrdemServicoMapper mapper) {
        this.ordemServicoRepository = ordemServicoRepository;
        this.itemOsRepository = itemOsRepository;
        this.fotoOsRepository = fotoOsRepository;
        this.veiculoRepository = veiculoRepository;
        this.clienteRepository = clienteRepository;
        this.oficinaRepository = oficinaRepository;
        this.planoLimiteService = planoLimiteService;
        this.mapper = mapper;
    }

  @Transactional
    public OsDtos.OsDetalheResponse criar(UUID oficinaId, OsDtos.CreateOsRequest request) {
        planoLimiteService.validarCriacaoOs(oficinaId);
        String placa = PlacaUtil.normalizar(request.placa());
        if (!PlacaUtil.valida(placa)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Placa inválida.");
        }
        Veiculo veiculo = veiculoRepository.findByOficinaIdAndPlacaIgnoreCase(oficinaId, placa).orElse(null);
        Cliente cliente;
        if (veiculo == null) {
            cliente = new Cliente();
            cliente.setId(UUID.randomUUID());
            cliente.setOficinaId(oficinaId);
            cliente.setNome(request.clienteNome().trim());
            cliente.setWhatsapp(WhatsAppUtil.normalizarBrasil(request.clienteWhatsapp()));
            clienteRepository.save(cliente);

            veiculo = new Veiculo();
            veiculo.setId(UUID.randomUUID());
            veiculo.setOficinaId(oficinaId);
            veiculo.setClienteId(cliente.getId());
            veiculo.setPlaca(placa);
            veiculo.setModelo(request.modelo());
            veiculo.setKmAtual(request.kmAtual());
            veiculoRepository.save(veiculo);
        } else {
            cliente = clienteRepository.findByIdAndOficinaId(veiculo.getClienteId(), oficinaId)
                    .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
            if (request.modelo() != null && !request.modelo().isBlank()) {
                veiculo.setModelo(request.modelo());
            }
            if (request.kmAtual() != null) {
                veiculo.setKmAtual(request.kmAtual());
            }
            cliente.setNome(request.clienteNome().trim());
            cliente.setWhatsapp(WhatsAppUtil.normalizarBrasil(request.clienteWhatsapp()));
            clienteRepository.save(cliente);
            veiculoRepository.save(veiculo);
        }

        var oficina = oficinaRepository.findByIdForUpdate(oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Oficina não encontrada."));
        long numero = oficina.getUltimoNumeroOs() + 1;
        oficina.setUltimoNumeroOs(numero);
        oficinaRepository.save(oficina);

        OrdemServico os = new OrdemServico();
        os.setId(UUID.randomUUID());
        os.setOficinaId(oficinaId);
        os.setVeiculoId(veiculo.getId());
        os.setNumeroOs(numero);
        os.setStatus(request.status() != null ? request.status() : StatusOs.ORCAMENTO);
        os.setDescricaoProblema(request.descricaoProblema());
        os.setDataRetornoPrevisto(request.dataRetornoPrevisto());
        os.setMotivoRetorno(request.motivoRetorno());
        os.setLembreteEnviado(false);

        List<ItemOs> itens = mapper.toEntities(os.getId(), request.itens());
        os.setValorTotal(mapper.totalItens(itens));
        ordemServicoRepository.save(os);
        itemOsRepository.saveAll(itens);
        return mapper.toDetalhe(os, veiculo, cliente, itens, List.of());
    }

    public List<OsDtos.OsResumoResponse> listar(UUID oficinaId, String busca) {
        String termo = busca == null ? "" : busca.trim();
        List<OrdemServico> lista = termo.isBlank()
                ? ordemServicoRepository.findByOficinaIdOrderByCriadoEmDesc(oficinaId)
                : ordemServicoRepository.buscar(oficinaId, termo, PlacaUtil.normalizar(termo));
        return lista.stream().limit(50).map(this::resumoSeguro).toList();
    }

    public OsDtos.OsDetalheResponse detalhar(UUID oficinaId, UUID osId) {
        OrdemServico os = buscarOs(oficinaId, osId);
        Veiculo veiculo = veiculoRepository.findByIdAndOficinaId(os.getVeiculoId(), oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Veículo não encontrado."));
        Cliente cliente = clienteRepository.findByIdAndOficinaId(veiculo.getClienteId(), oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
        var itens = itemOsRepository.findByOsIdOrderByDescricaoAsc(osId);
        var fotos = fotoOsRepository.findByOsIdOrderByIdAsc(osId);
        return mapper.toDetalhe(os, veiculo, cliente, itens, fotos);
    }

    @Transactional
    public OsDtos.OsDetalheResponse atualizar(UUID oficinaId, UUID osId, OsDtos.UpdateOsRequest request) {
        OrdemServico os = buscarOs(oficinaId, osId);
        if (request.descricaoProblema() != null) {
            os.setDescricaoProblema(request.descricaoProblema());
        }
        if (request.status() != null) {
            os.setStatus(request.status());
            if (request.status() == StatusOs.PAGO) {
                if (os.getPagoEm() == null) {
                    os.setPagoEm(Instant.now());
                }
            } else {
                os.setPagoEm(null);
            }
        }
        if (request.dataRetornoPrevisto() != null || request.motivoRetorno() != null) {
            if (request.dataRetornoPrevisto() != null) {
                os.setDataRetornoPrevisto(request.dataRetornoPrevisto());
            }
            if (request.motivoRetorno() != null) {
                os.setMotivoRetorno(request.motivoRetorno());
            }
        }
        if (request.itens() != null && !request.itens().isEmpty()) {
            itemOsRepository.deleteByOsId(osId);
            List<ItemOs> itens = mapper.toEntities(osId, request.itens());
            itemOsRepository.saveAll(itens);
            os.setValorTotal(mapper.totalItens(itens));
        }
        ordemServicoRepository.save(os);
        return detalhar(oficinaId, osId);
    }

    @Transactional
    public void marcarLembreteEnviado(UUID oficinaId, UUID osId) {
        OrdemServico os = buscarOs(oficinaId, osId);
        os.setLembreteEnviado(true);
        ordemServicoRepository.save(os);
    }

    public List<OsDtos.OsResumoResponse> listarRetornos(UUID oficinaId) {
        var hoje = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
        return ordemServicoRepository.findRetornosPendentes(oficinaId, hoje).stream()
                .map(this::resumoSeguro)
                .toList();
    }

    public OrdemServico buscarOs(UUID oficinaId, UUID osId) {
        return ordemServicoRepository.findByIdAndOficinaId(osId, oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Ordem de serviço não encontrada."));
    }

    private OsDtos.OsResumoResponse resumoSeguro(OrdemServico os) {
        Veiculo veiculo = veiculoRepository.findByIdAndOficinaId(os.getVeiculoId(), os.getOficinaId())
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Veículo não encontrado."));
        Cliente cliente = clienteRepository.findByIdAndOficinaId(veiculo.getClienteId(), os.getOficinaId())
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
        return mapper.toResumo(os, veiculo, cliente);
    }
}