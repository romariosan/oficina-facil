package br.com.oficinafacil.web.dto;

import br.com.oficinafacil.domain.StatusOs;
import br.com.oficinafacil.domain.TipoItemOs;
import br.com.oficinafacil.validation.Campos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OsDtos {

    private OsDtos() {}

    public record ItemRequest(
            @NotNull(message = "Informe se é peça ou serviço.") TipoItemOs tipo,
            @NotBlank(message = "Descreva a peça ou o serviço.")
            @Size(min = 2, max = 255, message = "Descrição: 2 a 255 caracteres.") String descricao,
            @NotNull(message = "Informe a quantidade.")
            @DecimalMin(value = "0.01", message = "Quantidade deve ser um número maior que zero.")
            @DecimalMax(value = "9999.99", message = "Quantidade máxima é 9999,99.")
            @Digits(integer = 4, fraction = 2, message = "Quantidade: até 2 casas decimais.") BigDecimal quantidade,
            @NotNull(message = "Informe o valor.")
            @DecimalMin(value = "0.01", message = "Valor deve ser um número maior que zero.")
            @DecimalMax(value = "999999.99", message = "Valor máximo é 999.999,99.")
            @Digits(integer = 6, fraction = 2, message = "Valor: até 2 casas decimais.") BigDecimal valorUnitario) {}

    public record CreateOsRequest(
            @NotBlank(message = "Informe o nome do cliente.") @Campos.Nome String clienteNome,
            @NotBlank(message = "Informe o WhatsApp do cliente.") @Campos.Celular String clienteWhatsapp,
            @NotBlank(message = "Informe a placa.") @Campos.Placa String placa,
            @Campos.Modelo String modelo,
            @Min(value = 0, message = "Km deve ser um número inteiro, a partir de 0.")
            @Max(value = 9_999_999, message = "Km máximo é 9.999.999.") Long kmAtual,
            @Size(max = 2000, message = "Problema: até 2000 caracteres.") String descricaoProblema,
            StatusOs status,
            LocalDate dataRetornoPrevisto,
            @Size(max = 255, message = "Motivo do retorno: até 255 caracteres.") String motivoRetorno,
            @NotEmpty(message = "Inclua ao menos uma peça ou serviço.") @Valid List<ItemRequest> itens) {}

    public record UpdateOsRequest(
            @Size(max = 2000, message = "Problema: até 2000 caracteres.") String descricaoProblema,
            StatusOs status,
            LocalDate dataRetornoPrevisto,
            @Size(max = 255, message = "Motivo do retorno: até 255 caracteres.") String motivoRetorno,
            @Valid List<ItemRequest> itens) {}

    public record ItemResponse(
            String id,
            TipoItemOs tipo,
            String descricao,
            BigDecimal quantidade,
            BigDecimal valorUnitario,
            BigDecimal subtotal) {}

    public record FotoResponse(String id, String urlImagem, String legenda) {}

    public record OsResumoResponse(
            String id,
            long numeroOs,
            StatusOs status,
            BigDecimal valorTotal,
            String placa,
            String modelo,
            String clienteNome,
            String clienteWhatsapp,
            Instant criadoEm,
            LocalDate dataRetornoPrevisto,
            boolean lembreteEnviado) {}

    public record OsDetalheResponse(
            String id,
            long numeroOs,
            StatusOs status,
            BigDecimal valorTotal,
            String descricaoProblema,
            LocalDate dataRetornoPrevisto,
            String motivoRetorno,
            boolean lembreteEnviado,
            Instant criadoEm,
            String placa,
            String modelo,
            Long kmAtual,
            String clienteNome,
            String clienteWhatsapp,
            List<ItemResponse> itens,
            List<FotoResponse> fotos) {}

    public record VeiculoPlacaResponse(
            String veiculoId,
            String placa,
            String modelo,
            Long kmAtual,
            String clienteId,
            String clienteNome,
            String clienteWhatsapp,
            List<OsResumoResponse> historico) {}

    public record DashboardResponse(
            long osMesAtual,
            long osAbertas,
            BigDecimal totalPendentePagamento,
            long retornosVencendo,
            int limiteGratisMes,
            int osRestantesGratis,
            String plano,
            Integer diasParaVencerPlano,
            String mesAtual,
            BigDecimal faturadoMes,
            long osPagasMes,
            BigDecimal ticketMedioMes) {}
}
