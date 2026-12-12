package br.com.oficinafacil.web.dto;

import br.com.oficinafacil.validation.Campos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Informe o nome da oficina.") @Campos.Nome String nome,
            @NotBlank(message = "Informe o e-mail.") @Campos.Email String email,
            @NotBlank(message = "Informe a senha.") @Size(min = 6, max = 72, message = "Senha: 6 a 72 caracteres.") String senha,
            @Campos.Celular(opcional = true) String telefoneWhatsapp,
            @Campos.Cidade String cidade,
            @Campos.Pix String chavePix) {}

    public record LoginRequest(
            @NotBlank(message = "Informe o e-mail.") @Campos.Email String email,
            @NotBlank(message = "Informe a senha.") @Size(min = 6, max = 72, message = "Senha: 6 a 72 caracteres.") String senha) {}

    public record CadastroSolicitarRequest(
            @NotBlank(message = "Informe o nome da oficina.") @Campos.Nome String nome,
            @NotBlank(message = "Informe o WhatsApp com DDD.") @Campos.Celular String whatsapp,
            @Campos.Cidade String cidade) {}

    public record OtpSolicitarRequest(
            @NotBlank(message = "Informe o WhatsApp com DDD.") @Campos.Celular String whatsapp) {}

    public record OtpVerificarRequest(
            @NotBlank(message = "Informe o WhatsApp com DDD.") @Campos.Celular String whatsapp,
            @NotBlank(message = "Digite o código de 6 números.") @Campos.Codigo String codigo) {}

    public record OtpSolicitarResponse(long validadeSegundos, long reenviarEmSegundos, String codigoSimulado) {}

    public record AtualizarPerfilRequest(@Campos.Pix String chavePix) {}

    public record AuthResponse(
            String token,
            OficinaResponse oficina) {}

    public record OficinaResponse(
            String id,
            String nome,
            String email,
            String telefoneWhatsapp,
            String cidade,
            String chavePix,
            String logoUrl,
            String plano,
            LocalDateTime planoExpiraEm,
            Integer limiteUsuarios,
            Integer limiteFotosPorOs,
            boolean logoNoPdf,
            boolean retornosLiberados) {}
}
