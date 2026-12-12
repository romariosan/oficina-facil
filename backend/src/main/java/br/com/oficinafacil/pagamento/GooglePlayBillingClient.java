package br.com.oficinafacil.pagamento;

public interface GooglePlayBillingClient {

    PlayReceipt validar(String purchaseToken, String productId);

    record PlayReceipt(boolean valido, String productId, String purchaseToken) {}
}
