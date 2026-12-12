import { Injectable } from '@angular/core';
import { ApiService } from './api.service';

export interface CheckoutPix {
  assinaturaId: string;
  valor: number;
  qrCodeBase64: string;
  pixCopiaCola: string;
  simulacao: boolean;
}

export interface StatusAssinatura {
  assinaturaId: string;
  status: 'PENDENTE' | 'PAGO' | 'EXPIRADO' | 'CANCELADO' | 'ESTORNADO';
  plano: string;
}

@Injectable({ providedIn: 'root' })
export class AssinaturaService {
  constructor(private api: ApiService) {}

  checkoutPix(plano: 'PRO' | 'EQUIPE', ciclo: 'MENSAL' | 'ANUAL') {
    return this.api.post<CheckoutPix>('/api/assinaturas/checkout-pix', { plano, ciclo });
  }

  status(id: string) {
    return this.api.get<StatusAssinatura>(`/api/assinaturas/${id}/status`);
  }

  simular(id: string) {
    return this.api.post<StatusAssinatura>(`/api/assinaturas/${id}/simular-pagamento`, {});
  }

  validarPlay(body: { purchaseToken: string; productId: string; plano: string; ciclo: string }) {
    return this.api.post<StatusAssinatura>('/api/assinaturas/google-play/validar', body);
  }

  equipe() {
    return this.api.get<{ id: string; nome: string; email: string; papel: string; ativo: boolean }[]>('/api/equipe');
  }

  convidar(body: { nome: string; email: string; senha: string }) {
    return this.api.post('/api/equipe', body);
  }

  remover(id: string) {
    return this.api.delete(`/api/equipe/${id}`);
  }
}
