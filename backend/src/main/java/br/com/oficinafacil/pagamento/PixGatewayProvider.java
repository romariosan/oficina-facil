package br.com.oficinafacil.pagamento;

import java.math.BigDecimal;
import java.util.UUID;

public interface PixGatewayProvider {

    PixCobranca criar(NovaCobrancaPix cobranca);

    WebhookPixEvent interpretar(String corpo, String token);

    boolean simulacao();

    record NovaCobrancaPix(
            UUID referencia,
            String nome,
            String email,
            String telefone,
            String documento,
            BigDecimal valor,
            String descricao) {}

    record PixCobranca(String gatewayTransactionId, String qrCodeBase64, String pixCopiaCola) {}

    record WebhookPixEvent(String gatewayTransactionId, boolean pago) {}
}
