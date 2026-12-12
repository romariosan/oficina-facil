package br.com.oficinafacil.web;

import br.com.oficinafacil.common.CurrentOficina;
import br.com.oficinafacil.domain.FotoOs;
import br.com.oficinafacil.repository.FotoOsRepository;
import br.com.oficinafacil.service.OrdemServicoService;
import br.com.oficinafacil.service.PlanoLimiteService;
import br.com.oficinafacil.storage.MediaStore;
import br.com.oficinafacil.web.dto.OsDtos;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/os")
public class OrdemServicoController {

    private final OrdemServicoService ordemServicoService;
    private final MediaStore mediaStore;
    private final FotoOsRepository fotoOsRepository;
    private final PlanoLimiteService planoLimiteService;

    public OrdemServicoController(
            OrdemServicoService ordemServicoService,
            MediaStore mediaStore,
            FotoOsRepository fotoOsRepository,
            PlanoLimiteService planoLimiteService) {
        this.ordemServicoService = ordemServicoService;
        this.mediaStore = mediaStore;
        this.fotoOsRepository = fotoOsRepository;
        this.planoLimiteService = planoLimiteService;
    }

    @GetMapping
    public List<OsDtos.OsResumoResponse> listar(@RequestParam(required = false) String q) {
        return ordemServicoService.listar(CurrentOficina.id(), q);
    }

    @GetMapping("/retornos")
    public List<OsDtos.OsResumoResponse> retornos() {
        planoLimiteService.exigirRetornos(CurrentOficina.id());
        return ordemServicoService.listarRetornos(CurrentOficina.id());
    }

    @GetMapping("/{id}")
    public OsDtos.OsDetalheResponse detalhe(@PathVariable UUID id) {
        return ordemServicoService.detalhar(CurrentOficina.id(), id);
    }

    @PostMapping
    public OsDtos.OsDetalheResponse criar(@Valid @RequestBody OsDtos.CreateOsRequest request) {
        return ordemServicoService.criar(CurrentOficina.id(), request);
    }

    @PutMapping("/{id}")
    public OsDtos.OsDetalheResponse atualizar(@PathVariable UUID id, @Valid @RequestBody OsDtos.UpdateOsRequest request) {
        return ordemServicoService.atualizar(CurrentOficina.id(), id, request);
    }

    @PatchMapping("/{id}/lembrete-enviado")
    public void lembreteEnviado(@PathVariable UUID id) {
        ordemServicoService.marcarLembreteEnviado(CurrentOficina.id(), id);
    }

    @PostMapping("/{id}/fotos")
    public OsDtos.FotoResponse foto(@PathVariable UUID id, @RequestPart("file") MultipartFile file) {
        ordemServicoService.buscarOs(CurrentOficina.id(), id);
        planoLimiteService.exigirFoto(CurrentOficina.id(), id);
        String url = mediaStore.saveOsFoto(file);
        FotoOs foto = new FotoOs();
        foto.setId(UUID.randomUUID());
        foto.setOsId(id);
        foto.setUrlImagem(url);
        fotoOsRepository.save(foto);
        return new OsDtos.FotoResponse(foto.getId().toString(), url, foto.getLegenda());
    }
}