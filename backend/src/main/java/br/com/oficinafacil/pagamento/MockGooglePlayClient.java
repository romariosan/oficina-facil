package br.com.oficinafacil.pagamento;

public class MockGooglePlayClient implements GooglePlayBillingClient {

    @Override
    public PlayReceipt validar(String purchaseToken, String productId) {
        boolean valido = purchaseToken != null
                && !purchaseToken.isBlank()
                && !purchaseToken.startsWith("invalid");
        return new PlayReceipt(valido, productId, purchaseToken);
    }
}
