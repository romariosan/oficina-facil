package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.common.WhatsAppUtil;
import br.com.oficinafacil.config.WhatsappProperties;
import br.com.oficinafacil.domain.CodigoOtp;
import br.com.oficinafacil.domain.FinalidadeOtp;
import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.repository.CodigoOtpRepository;
import br.com.oficinafacil.web.dto.AuthDtos;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class OtpAuthService {

    static final Duration VALIDADE = Duration.ofMinutes(10);
    static final Duration INTERVALO_REENVIO = Duration.ofSeconds(60);
    static final int MAXIMO_POR_HORA = 5;
    static final int MAXIMO_TENTATIVAS = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final CodigoOtpRepository codigos;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;
    private final WhatsappBotService whatsappBot;
    private final WhatsappProperties whatsappProperties;

    public OtpAuthService(
            CodigoOtpRepository codigos,
            AuthService authService,
            PasswordEncoder passwordEncoder,
            WhatsappBotService whatsappBot,
            WhatsappProperties whatsappProperties) {
        this.codigos = codigos;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
        this.whatsappBot = whatsappBot;
        this.whatsappProperties = whatsappProperties;
    }

    @Transactional
    public AuthDtos.OtpSolicitarResponse solicitarCadastro(AuthDtos.CadastroSolicitarRequest request) {
        String whatsapp = exigirCelular(request.whatsapp());
        if (request.nome() == null || request.nome().isBlank()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Informe o nome da oficina.");
        }
        if (authService.localizarPorWhatsapp(whatsapp).isPresent()) {
            throw new AppException(HttpStatus.CONFLICT, "Este WhatsApp já tem conta. Entre com o código.");
        }
        String codigo = gerarEEnviar(whatsapp, FinalidadeOtp.CADASTRO, request.nome().trim(),
                blankToNull(request.cidade()),
                "Oficina Fácil: seu código para criar a conta é " + "{codigo}"
                        + ". Ele vale por 10 minutos. Se não foi você, ignore esta mensagem.");
        return resposta(codigo);
    }

    @Transactional(noRollbackFor = AppException.class)
    public AuthDtos.AuthResponse confirmarCadastro(AuthDtos.OtpVerificarRequest request) {
        String whatsapp = exigirCelular(request.whatsapp());
        CodigoOtp pendente = validarCodigo(whatsapp, FinalidadeOtp.CADASTRO, request.codigo());
        if (authService.localizarPorWhatsapp(whatsapp).isPresent()) {
            pendente.setUtilizado(true);
            throw new AppException(HttpStatus.CONFLICT, "Este WhatsApp já tem conta.");
        }
        pendente.setUtilizado(true);
        return authService.criarContaPorWhatsapp(pendente.getNome(), whatsapp, pendente.getCidade());
    }

    @Transactional
    public AuthDtos.OtpSolicitarResponse solicitarLogin(AuthDtos.OtpSolicitarRequest request) {
        String whatsapp = exigirCelular(request.whatsapp());
        authService.localizarPorWhatsapp(whatsapp)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND,
                        "Número de WhatsApp não cadastrado. Crie a conta grátis."));
        String codigo = gerarEEnviar(whatsapp, FinalidadeOtp.LOGIN, null, null,
                "Oficina Fácil: seu código para entrar é " + "{codigo}"
                        + ". Ele vale por 10 minutos. Se não foi você, ignore esta mensagem.");
        return resposta(codigo);
    }

    @Transactional(noRollbackFor = AppException.class)
    public AuthDtos.AuthResponse verificarLogin(AuthDtos.OtpVerificarRequest request) {
        String whatsapp = exigirCelular(request.whatsapp());
        CodigoOtp aberto = validarCodigo(whatsapp, FinalidadeOtp.LOGIN, request.codigo());
        Oficina oficina = authService.localizarPorWhatsapp(whatsapp)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Número de WhatsApp não cadastrado."));
        aberto.setUtilizado(true);
        return authService.tokenDaOficina(oficina);
    }

    private String gerarEEnviar(
            String whatsapp,
            FinalidadeOtp finalidade,
            String nome,
            String cidade,
            String modeloMensagem) {
        Instant agora = Instant.now();
        codigos.findFirstByWhatsappAndFinalidadeOrderByCriadoEmDesc(whatsapp, finalidade).ifPresent(ultimo -> {
            if (ultimo.getCriadoEm().plus(INTERVALO_REENVIO).isAfter(agora)) {
                throw new AppException(HttpStatus.TOO_MANY_REQUESTS, "Aguarde para pedir outro código.");
            }
        });
        if (codigos.countByWhatsappAndFinalidadeAndCriadoEmAfter(
                whatsapp, finalidade, agora.minus(Duration.ofHours(1))) >= MAXIMO_POR_HORA) {
            throw new AppException(HttpStatus.TOO_MANY_REQUESTS, "Muitos pedidos. Tente mais tarde.");
        }

        String codigo = "%06d".formatted(RANDOM.nextInt(1_000_000));
        codigos.findFirstByWhatsappAndFinalidadeAndUtilizadoFalseOrderByCriadoEmDesc(whatsapp, finalidade)
                .ifPresent(aberto -> aberto.setUtilizado(true));

        CodigoOtp registro = new CodigoOtp();
        registro.setId(UUID.randomUUID());
        registro.setWhatsapp(whatsapp);
        registro.setFinalidade(finalidade);
        registro.setNome(nome);
        registro.setCidade(cidade);
        registro.setCodigoHash(passwordEncoder.encode(codigo));
        registro.setTentativas(0);
        registro.setUtilizado(false);
        registro.setCriadoEm(agora);
        registro.setExpiraEm(agora.plus(VALIDADE));
        codigos.save(registro);

        whatsappBot.enviarTexto(whatsapp, modeloMensagem.replace("{codigo}", codigo));
        return codigo;
    }

    private CodigoOtp validarCodigo(String whatsapp, FinalidadeOtp finalidade, String informado) {
        CodigoOtp aberto = codigos.findFirstByWhatsappAndFinalidadeAndUtilizadoFalseOrderByCriadoEmDesc(
                        whatsapp, finalidade)
                .orElseThrow(() -> new AppException(HttpStatus.GONE, "Peça um código novo."));
        if (aberto.getExpiraEm().isBefore(Instant.now()) || aberto.getTentativas() >= MAXIMO_TENTATIVAS) {
            aberto.setUtilizado(true);
            throw new AppException(HttpStatus.GONE, "Código expirado. Peça outro.");
        }
        if (informado == null || !passwordEncoder.matches(informado.trim(), aberto.getCodigoHash())) {
            aberto.setTentativas(aberto.getTentativas() + 1);
            if (aberto.getTentativas() >= MAXIMO_TENTATIVAS) {
                aberto.setUtilizado(true);
                throw new AppException(HttpStatus.GONE, "Muitas tentativas. Peça um novo código.");
            }
            throw new AppException(HttpStatus.BAD_REQUEST, "Código incorreto. Confira a mensagem no WhatsApp.");
        }
        return aberto;
    }

    private AuthDtos.OtpSolicitarResponse resposta(String codigo) {
        String simulado = whatsappProperties.exporCodigoDev() || whatsappProperties.mock() ? codigo : null;
        return new AuthDtos.OtpSolicitarResponse(VALIDADE.toSeconds(), INTERVALO_REENVIO.toSeconds(), simulado);
    }

    private static String exigirCelular(String informado) {
        String whatsapp = WhatsAppUtil.canonicoNacional(informado);
        if (!WhatsAppUtil.celularBrasileiro(whatsapp)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Informe um celular com DDD.");
        }
        return whatsapp;
    }

    private static String blankToNull(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
