export interface CompraPlay {
  purchaseToken: string;
  productId: string;
}

export async function comprarNaLoja(productId: string): Promise<CompraPlay | null> {
  const capacitor = (window as unknown as { Capacitor?: { isNativePlatform?: () => boolean; Plugins?: Record<string, { purchaseProduct?: (opts: { productIdentifier: string }) => Promise<Record<string, string>> }> } }).Capacitor;
  if (!capacitor?.isNativePlatform?.()) {
    return null;
  }
  const plugin = capacitor.Plugins?.['NativePurchases'];
  if (!plugin?.purchaseProduct) {
    return null;
  }
  const result = await plugin.purchaseProduct({ productIdentifier: productId });
  const purchaseToken = result['purchaseToken'] || result['transactionId'];
  if (!purchaseToken) {
    return null;
  }
  return { purchaseToken, productId };
}
