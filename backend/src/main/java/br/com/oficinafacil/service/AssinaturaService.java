package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.domain.Assinatura;
import br.com.oficinafacil.domain.Ciclo;
import br.com.oficinafacil.domain.MetodoPagamento;
import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.domain.StatusAssinatura;
import br.com.oficinafacil.pagamento.GooglePlayBillingClient;
import br.com.oficinafacil.pagamento.PixGatewayProvider;
import br.com.oficinafacil.repository.AssinaturaRepository;
import br.com.oficinafacil.repository.OficinaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AssinaturaService {

    private final AssinaturaRepository assinaturaRepository;
    private final OficinaRepository oficinaRepository;
    private final PixGatewayProvider pixGateway;
    private final GooglePlayBillingClient googlePlay;

    public AssinaturaService(
            AssinaturaRepository assinaturaRepository,
            OficinaRepository oficinaRepository,
            PixGatewayProvider pixGateway,
            GooglePlayBillingClient googlePlay) {
        this.assinaturaRepository = assinaturaRepository;
        this.oficinaRepository = oficinaRepository;
        this.pixGateway = pixGateway;
        this.googlePlay = googlePlay;
    }

    @Transactional
    public Checkout criarPix(UUID oficinaId, PlanoOficina plano, Ciclo ciclo, String documento) {
        Oficina oficina = oficinaRepository.findById(oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Oficina não encontrada."));
        var valor = RegrasPlano.preco(plano, ciclo);
        UUID id = UUID.randomUUID();
        var cobranca = pixGateway.criar(new PixGatewayProvider.NovaCobrancaPix(
                id,
                oficina.getNome(),
                oficina.getEmail(),
                oficina.getTelefoneWhatsapp(),
                documento,
                valor,
                "Oficina Fácil " + plano.name() + " " + ciclo.name()));
        Assinatura assinatura = new Assinatura();
        assinatura.setId(id);
        assinatura.setOficinaId(oficinaId);
        assinatura.setPlanoContratado(plano);
        assinatura.setCiclo(ciclo);
        assinatura.setValor(valor);
        assinatura.setMetodoPagamento(MetodoPagamento.PIX);
        assinatura.setGatewayTransactionId(cobranca.gatewayTransactionId());
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assinatura.setQrCodeBase64(cobranca.qrCodeBase64());
        assinatura.setPixCopiaCola(cobranca.pixCopiaCola());
        assinatura.setCriadoEm(RegrasPlano.agora());
        assinaturaRepository.save(assinatura);
        return new Checkout(id, valor, cobranca.qrCodeBase64(), cobranca.pixCopiaCola(), pixGateway.simulacao());
    }

    @Transactional(readOnly = true)
    public Status consultar(UUID oficinaId, UUID assinaturaId) {
        Assinatura assinatura = assinaturaRepository.findByIdAndOficinaId(assinaturaId, oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NAO_ENCONTRADO", "Assinatura não encontrada."));
        return new Status(assinatura.getId(), assinatura.getStatus().name(), assinatura.getPlanoContratado().name());
    }

    @Transactional
    public boolean confirmarPix(String gatewayTransactionId) {
        if (gatewayTransactionId == null || gatewayTransactionId.isBlank()) {
            return false;
        }
        Assinatura assinatura = assinaturaRepository.lockByGatewayTransactionId(gatewayTransactionId).orElse(null);
        if (assinatura == null) {
            return false;
        }
        if (assinatura.getStatus() == StatusAssinatura.PAGO) {
            return true;
        }
        if (assinatura.getStatus() != StatusAssinatura.PENDENTE) {
            return false;
        }
        ativar(assinatura);
        return true;
    }

    @Transactional
    public Status simularPagamento(UUID oficinaId, UUID assinaturaId) {
        if (!pixGateway.simulacao()) {
            throw new AppException(HttpStatus.NOT_FOUND, "NAO_DISPONIVEL", "Simulação só existe no ambiente local.");
        }
        Assinatura assinatura = assinaturaRepository.findByIdAndOficinaId(assinaturaId, oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NAO_ENCONTRADO", "Assinatura não encontrada."));
        confirmarPix(assinatura.getGatewayTransactionId());
        return consultar(oficinaId, assinaturaId);
    }

    @Transactional
    public Status validarGooglePlay(UUID oficinaId, String purchaseToken, String productId, PlanoOficina plano, Ciclo ciclo) {
        var recibo = googlePlay.validar(purchaseToken, productId);
        if (!recibo.valido()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "COMPRA_INVALIDA", "A Google Play não reconheceu essa compra.");
        }
        PlanoOficina planoEfetivo = RegrasPlano.planoDoProduto(productId);
        Ciclo cicloEfetivo = RegrasPlano.cicloDoProduto(productId);
        if (planoEfetivo == null) {
            planoEfetivo = plano;
        }
        if (productId != null && productId.toLowerCase().contains("anual")) {
            cicloEfetivo = Ciclo.ANUAL;
        } else if (productId != null && productId.toLowerCase().contains("mensal")) {
            cicloEfetivo = Ciclo.MENSAL;
        } else if (cicloEfetivo == null) {
            cicloEfetivo = ciclo;
        }
        Assinatura existente = assinaturaRepository.findByGatewayTransactionId(purchaseToken).orElse(null);
        if (existente != null) {
            if (!existente.getOficinaId().equals(oficinaId)) {
                throw new AppException(HttpStatus.NOT_FOUND, "NAO_ENCONTRADO", "Assinatura não encontrada.");
            }
            return new Status(existente.getId(), existente.getStatus().name(), existente.getPlanoContratado().name());
        }
        Assinatura assinatura = new Assinatura();
        assinatura.setId(UUID.randomUUID());
        assinatura.setOficinaId(oficinaId);
        assinatura.setPlanoContratado(planoEfetivo);
        assinatura.setCiclo(cicloEfetivo);
        assinatura.setValor(RegrasPlano.preco(planoEfetivo, cicloEfetivo));
        assinatura.setMetodoPagamento(MetodoPagamento.GOOGLE_PLAY);
        assinatura.setGatewayTransactionId(purchaseToken);
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assinatura.setCriadoEm(RegrasPlano.agora());
        assinaturaRepository.saveAndFlush(assinatura);
        ativar(assinatura);
        Oficina oficina = oficinaRepository.findById(oficinaId).orElseThrow();
        oficina.setGooglePlayPurchaseToken(purchaseToken);
        oficinaRepository.save(oficina);
        return new Status(assinatura.getId(), assinatura.getStatus().name(), assinatura.getPlanoContratado().name());
    }

    @Transactional
    public void processarGoogle(String notificationType, String purchaseToken, String eventId, String productId) {
        if (purchaseToken == null || purchaseToken.isBlank() || notificationType == null) {
            return;
        }
        String tipo = notificationType.toUpperCase();
        if ("SUBSCRIPTION_CANCELED".equals(tipo) || "3".equals(notificationType)) {
            cancelarGoogle(purchaseToken);
            return;
        }
        if ("SUBSCRIPTION_EXPIRED".equals(tipo) || "13".equals(notificationType)) {
            expirarGoogle(purchaseToken);
            return;
        }
        if (!"SUBSCRIPTION_RENEWED".equals(tipo) && !"2".equals(notificationType)) {
            return;
        }
        String tx = (eventId == null || eventId.isBlank())
                ? "gp-renew:" + purchaseToken + ":" + RegrasPlano.agora().toLocalDate()
                : "gp:" + eventId;
        if (assinaturaRepository.findByGatewayTransactionId(tx).isPresent()) {
            return;
        }
        Oficina oficina = oficinaRepository.findByGooglePlayPurchaseToken(purchaseToken).orElse(null);
        if (oficina == null) {
            return;
        }
        PlanoOficina plano = RegrasPlano.planoDoProduto(productId);
        Ciclo ciclo = RegrasPlano.cicloDoProduto(productId);
        if (plano == null) {
            plano = oficina.getPlano() == PlanoOficina.EQUIPE ? PlanoOficina.EQUIPE : PlanoOficina.PRO;
        }
        Assinatura anterior = assinaturaRepository
                .findFirstByOficinaIdAndMetodoPagamentoAndStatusOrderByCriadoEmDesc(
                        oficina.getId(), MetodoPagamento.GOOGLE_PLAY, StatusAssinatura.PAGO)
                .orElse(null);
        if (anterior != null && (productId == null || productId.isBlank())) {
            ciclo = anterior.getCiclo();
            plano = anterior.getPlanoContratado();
        }
        Assinatura assinatura = new Assinatura();
        assinatura.setId(UUID.randomUUID());
        assinatura.setOficinaId(oficina.getId());
        assinatura.setPlanoContratado(plano);
        assinatura.setCiclo(ciclo == null ? Ciclo.MENSAL : ciclo);
        assinatura.setValor(RegrasPlano.preco(assinatura.getPlanoContratado(), assinatura.getCiclo()));
        assinatura.setMetodoPagamento(MetodoPagamento.GOOGLE_PLAY);
        assinatura.setGatewayTransactionId(tx);
        assinatura.setStatus(StatusAssinatura.PENDENTE);
        assinatura.setCriadoEm(RegrasPlano.agora());
        assinaturaRepository.saveAndFlush(assinatura);
        ativar(assinatura);
    }

    private void cancelarGoogle(String purchaseToken) {
        Oficina oficina = oficinaRepository.findByGooglePlayPurchaseToken(purchaseToken).orElse(null);
        if (oficina == null) {
            return;
        }
        assinaturaRepository
                .findFirstByOficinaIdAndMetodoPagamentoAndStatusOrderByCriadoEmDesc(
                        oficina.getId(), MetodoPagamento.GOOGLE_PLAY, StatusAssinatura.PAGO)
                .ifPresent(assinatura -> {
                    assinatura.setStatus(StatusAssinatura.CANCELADO);
                    assinaturaRepository.save(assinatura);
                });
    }

    private void expirarGoogle(String purchaseToken) {
        Oficina oficina = oficinaRepository.findByGooglePlayPurchaseToken(purchaseToken).orElse(null);
        if (oficina == null) {
            return;
        }
        oficina.setPlano(PlanoOficina.GRATIS);
        oficina.setMetodoAssinaturaAtiva(null);
        RegrasPlano.aplicarLimites(oficina);
        oficinaRepository.save(oficina);
        assinaturaRepository
                .findFirstByOficinaIdAndMetodoPagamentoAndStatusOrderByCriadoEmDesc(
                        oficina.getId(), MetodoPagamento.GOOGLE_PLAY, StatusAssinatura.PAGO)
                .ifPresent(assinatura -> {
                    assinatura.setStatus(StatusAssinatura.EXPIRADO);
                    assinaturaRepository.save(assinatura);
                });
    }

    private void ativar(Assinatura assinatura) {
        assinatura.setStatus(StatusAssinatura.PAGO);
        assinatura.setPagoEm(RegrasPlano.agora());
        Oficina oficina = oficinaRepository.findById(assinatura.getOficinaId())
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Oficina não encontrada."));
        LocalDateTime agora = RegrasPlano.agora();
        LocalDateTime base = oficina.getPlanoExpiraEm() != null && oficina.getPlanoExpiraEm().isAfter(agora)
                ? oficina.getPlanoExpiraEm()
                : agora;
        oficina.setPlanoExpiraEm(base.plusDays(RegrasPlano.dias(assinatura.getCiclo())));
        oficina.setPlano(assinatura.getPlanoContratado());
        oficina.setMetodoAssinaturaAtiva(assinatura.getMetodoPagamento());
        RegrasPlano.aplicarLimites(oficina);
        oficinaRepository.save(oficina);
        assinaturaRepository.save(assinatura);
    }

    public record Checkout(
            UUID assinaturaId,
            java.math.BigDecimal valor,
            String qrCodeBase64,
            String pixCopiaCola,
            boolean simulacao) {}

    public record Status(UUID assinaturaId, String status, String plano) {}
}
