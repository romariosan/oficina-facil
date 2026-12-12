package br.com.oficinafacil.web;

import br.com.oficinafacil.common.CurrentOficina;
import br.com.oficinafacil.service.VeiculoService;
import br.com.oficinafacil.web.dto.OsDtos;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/veiculos")
public class VeiculoController {

    private final VeiculoService veiculoService;

    public VeiculoController(VeiculoService veiculoService) {
        this.veiculoService = veiculoService;
    }

    @GetMapping("/por-placa/{placa}")
    public OsDtos.VeiculoPlacaResponse porPlaca(@PathVariable String placa) {
        return veiculoService.buscarPorPlaca(CurrentOficina.id(), placa);
    }
}