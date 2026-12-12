package br.com.oficinafacil.web;

import br.com.oficinafacil.common.CurrentOficina;
import br.com.oficinafacil.domain.Ciclo;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.service.AssinaturaService;
import br.com.oficinafacil.service.EquipeService;
import br.com.oficinafacil.validation.Campos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class AssinaturaController {

    private final AssinaturaService assinaturaService;
    private final EquipeService equipeService;

    public AssinaturaController(AssinaturaService assinaturaService, EquipeService equipeService) {
        this.assinaturaService = assinaturaService;
        this.equipeService = equipeService;
    }

    @PostMapping("/api/assinaturas/checkout-pix")
    public AssinaturaService.Checkout checkout(@Valid @RequestBody CheckoutPixRequest request) {
        return assinaturaService.criarPix(CurrentOficina.id(), request.plano(), request.ciclo(), request.documento());
    }

    @GetMapping("/api/assinaturas/{id}/status")
    public AssinaturaService.Status status(@PathVariable UUID id) {
        return assinaturaService.consultar(CurrentOficina.id(), id);
    }

    @PostMapping("/api/assinaturas/{id}/simular-pagamento")
    public AssinaturaService.Status simular(@PathVariable UUID id) {
        return assinaturaService.simularPagamento(CurrentOficina.id(), id);
    }

    @PostMapping("/api/assinaturas/google-play/validar")
    public AssinaturaService.Status googlePlay(@Valid @RequestBody GooglePlayRequest request) {
        return assinaturaService.validarGooglePlay(
                CurrentOficina.id(),
                request.purchaseToken(),
                request.productId(),
                request.plano(),
                request.ciclo());
    }

    @GetMapping("/api/equipe")
    public List<EquipeService.Membro> equipe() {
        return equipeService.listar(CurrentOficina.id());
    }

    @PostMapping("/api/equipe")
    public EquipeService.Membro convidar(@Valid @RequestBody EquipeRequest request) {
        return equipeService.convidar(CurrentOficina.id(), request.nome(), request.email(), request.senha());
    }

    @DeleteMapping("/api/equipe/{id}")
    public void remover(@PathVariable UUID id) {
        equipeService.remover(CurrentOficina.id(), id);
    }

    public record CheckoutPixRequest(
            @NotNull(message = "Escolha o plano.") PlanoOficina plano,
            @NotNull(message = "Escolha o ciclo.") Ciclo ciclo,
            @Size(max = 18, message = "CPF/CNPJ inválido.") String documento) {}

    public record GooglePlayRequest(
            @NotBlank(message = "Token da compra ausente.") @Size(max = 4000, message = "Token da compra inválido.") String purchaseToken,
            @NotBlank(message = "Produto ausente.") @Size(max = 200, message = "Produto inválido.") String productId,
            @NotNull PlanoOficina plano,
            @NotNull Ciclo ciclo) {}

    public record EquipeRequest(
            @NotBlank(message = "Informe o nome.") @Campos.Nome String nome,
            @NotBlank(message = "Informe o e-mail.") @Campos.Email String email,
            @NotBlank(message = "Informe a senha.") @Size(min = 6, max = 72, message = "Senha: 6 a 72 caracteres.") String senha) {}
}
