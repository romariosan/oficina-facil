import { ChangeDetectorRef, Component, OnDestroy } from '@angular/core';
import { ModalController, ToastController } from '@ionic/angular/lazy';
import { Subscription, interval, startWith, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { comprarNaLoja } from '../core/play-billing';

type PlanoPago = 'PRO' | 'EQUIPE';
type Ciclo = 'MENSAL' | 'ANUAL';

interface CheckoutPix {
  assinaturaId: string;
  valor: number;
  qrCodeBase64: string;
  pixCopiaCola: string;
  simulacao: boolean;
}

interface StatusAssinatura {
  assinaturaId: string;
  status: string;
  plano: string;
}

@Component({
  selector: 'app-upgrade-pro-modal',
  standalone: false,
  template: `
    <ion-header>
      <ion-toolbar>
        <ion-title>Seja Pro</ion-title>
        <ion-buttons slot="end">
          <ion-button class="cta-thumb" (click)="fechar()">Fechar</ion-button>
        </ion-buttons>
      </ion-toolbar>
    </ion-header>

    <ion-content class="ion-padding" *ngIf="!sucesso">
      <ion-segment [(ngModel)]="ciclo" [disabled]="!!pix">
        <ion-segment-button value="MENSAL">
          <ion-label>Mensal</ion-label>
        </ion-segment-button>
        <ion-segment-button value="ANUAL">
          <ion-label>Anual</ion-label>
        </ion-segment-button>
      </ion-segment>

      <div class="cards" *ngIf="!pix">
        <button type="button" class="plano-card" [class.ativo]="plano === 'PRO'" (click)="plano = 'PRO'">
          <span class="selo">Mais Escolhido</span>
          <strong>Pro</strong>
          <p>OS e fotos ilimitadas, logo no PDF e retornos.</p>
          <b>R$ {{ preco('PRO') }}{{ sufixo() }}</b>
        </button>
        <button type="button" class="plano-card" [class.ativo]="plano === 'EQUIPE'" (click)="plano = 'EQUIPE'">
          <strong>Equipe</strong>
          <p>Tudo do Pro, com até 5 usuários na mesma oficina.</p>
          <b>R$ {{ preco('EQUIPE') }}{{ sufixo() }}</b>
        </button>
      </div>

      <div class="acoes" *ngIf="!pix">
        <ion-button expand="block" class="cta-thumb" [disabled]="enviando" (click)="pagarCartao()">
          Pagar com cartão
        </ion-button>
        <ion-button expand="block" fill="outline" class="cta-thumb" [disabled]="enviando" (click)="pagarPix()">
          Pagar com Pix
        </ion-button>
      </div>

      <div *ngIf="pix" class="pix">
        <p class="valor">R$ {{ pix.valor | number:'1.2-2' }}</p>
        <img [src]="qrSrc()" alt="QR Code Pix" />
        <ion-button expand="block" class="cta-thumb copiar" (click)="copiar()">Copiar código</ion-button>
        <ion-button
          *ngIf="pix.simulacao"
          expand="block"
          color="success"
          class="cta-thumb"
          [disabled]="enviando"
          (click)="simular()"
        >
          Simular pagamento
        </ion-button>
        <p class="aguardando">Aguardando o Pix… a tela atualiza sozinha.</p>
      </div>
    </ion-content>

    <ion-content *ngIf="sucesso" class="ion-padding sucesso">
      <div class="ok-pop">✓</div>
      <h2>Pagamento confirmado</h2>
      <p>Seu plano já está ativo nesta oficina.</p>
    </ion-content>
  `,
  styles: [
    `
      ion-button {
        min-height: 48px;
      }
      .cards {
        display: grid;
        gap: 12px;
        margin: 16px 0;
      }
      .plano-card {
        text-align: left;
        border: 2px solid var(--ion-color-light-shade, #ddd);
        border-radius: 16px;
        padding: 16px;
        background: var(--ion-background-color, #fff);
        min-height: 48px;
      }
      .plano-card.ativo {
        border-color: var(--ion-color-primary);
      }
      .selo {
        display: inline-block;
        background: var(--ion-color-primary);
        color: #fff;
        border-radius: 999px;
        font-size: 12px;
        padding: 2px 8px;
        margin-bottom: 8px;
      }
      .pix {
        text-align: center;
      }
      .pix img {
        width: 240px;
        height: 240px;
        margin: 8px auto;
      }
      .copiar {
        font-size: 1.2rem;
        min-height: 64px;
      }
      .sucesso {
        text-align: center;
        padding-top: 48px;
      }
      .ok-pop {
        font-size: 72px;
        animation: okpop 0.6s ease;
      }
      @keyframes okpop {
        from {
          transform: scale(0.2);
          opacity: 0;
        }
        to {
          transform: scale(1);
          opacity: 1;
        }
      }
    `,
  ],
})
export class UpgradeProModalComponent implements OnDestroy {
  ciclo: Ciclo = 'MENSAL';
  plano: PlanoPago = 'PRO';
  enviando = false;
  sucesso = false;
  pix: CheckoutPix | null = null;
  private poll?: Subscription;

  constructor(
    private modalCtrl: ModalController,
    private api: ApiService,
    private auth: AuthService,
    private toast: ToastController,
    private cd: ChangeDetectorRef,
  ) {}

  ngOnDestroy(): void {
    this.pararPoll();
  }

  preco(plano: PlanoPago): string {
    if (this.ciclo === 'ANUAL') {
      return plano === 'PRO' ? '499,00' : '899,00';
    }
    return plano === 'PRO' ? '49,90' : '89,90';
  }

  sufixo(): string {
    return this.ciclo === 'ANUAL' ? '/ano · 2 meses grátis' : '/mês';
  }

  qrSrc(): string {
    const raw = this.pix?.qrCodeBase64 ?? '';
    return raw.startsWith('data:') ? raw : `data:image/png;base64,${raw}`;
  }

  async pagarCartao(): Promise<void> {
    if (this.enviando) return;
    this.enviando = true;
    const productId = `oficina_${this.plano === 'EQUIPE' ? 'equipe' : 'pro'}_${this.ciclo === 'ANUAL' ? 'anual' : 'mensal'}`;
    try {
      const nativo = await comprarNaLoja(productId);
      const purchaseToken = nativo?.purchaseToken ?? (!environment.production ? `mock-gp-${crypto.randomUUID()}` : null);
      if (!purchaseToken) {
        this.enviando = false;
        await this.aviso('Compras da loja indisponíveis neste aparelho.');
        return;
      }
      this.api
        .post<StatusAssinatura>('/api/assinaturas/google-play/validar', {
          purchaseToken,
          productId,
          plano: this.plano,
          ciclo: this.ciclo,
        })
        .subscribe({
          next: (s) => {
            this.enviando = false;
            this.cd.detectChanges();
            if (s.status === 'PAGO') void this.confirmar();
          },
          error: (e) => {
            this.enviando = false;
            this.cd.detectChanges();
            void this.aviso(ApiService.erroAmigavel(e).message);
          },
        });
    } catch {
      this.enviando = false;
      await this.aviso('Não foi possível abrir a loja.');
    }
  }

  pagarPix(): void {
    if (this.enviando) return;
    this.enviando = true;
    this.api
      .post<CheckoutPix>('/api/assinaturas/checkout-pix', { plano: this.plano, ciclo: this.ciclo })
      .subscribe({
        next: (pix) => {
          this.enviando = false;
          this.pix = pix;
          this.cd.detectChanges();
          this.vigiar(pix.assinaturaId);
        },
        error: (e) => {
          this.enviando = false;
          this.cd.detectChanges();
          void this.aviso(ApiService.erroAmigavel(e).message);
        },
      });
  }

  async copiar(): Promise<void> {
    const codigo = this.pix?.pixCopiaCola ?? '';
    try {
      await navigator.clipboard.writeText(codigo);
    } catch {
      const area = document.createElement('textarea');
      area.value = codigo;
      document.body.appendChild(area);
      area.select();
      document.execCommand('copy');
      area.remove();
    }
    await this.aviso('Código Pix copiado', 'success');
  }

  simular(): void {
    if (!this.pix || this.enviando) return;
    this.enviando = true;
    this.api.post<StatusAssinatura>(`/api/assinaturas/${this.pix.assinaturaId}/simular-pagamento`, {}).subscribe({
      next: (s) => {
        this.enviando = false;
        this.cd.detectChanges();
        if (s.status === 'PAGO') void this.confirmar();
      },
      error: (e) => {
        this.enviando = false;
        this.cd.detectChanges();
        void this.aviso(ApiService.erroAmigavel(e).message);
      },
    });
  }

  fechar(): void {
    this.pararPoll();
    void this.modalCtrl.dismiss();
  }

  private vigiar(id: string): void {
    this.pararPoll();
    this.poll = interval(4000)
      .pipe(
        startWith(0),
        switchMap(() => this.api.get<StatusAssinatura>(`/api/assinaturas/${id}/status`)),
      )
      .subscribe({
        next: (s) => {
          if (s.status === 'PAGO') void this.confirmar();
        },
      });
  }

  private async confirmar(): Promise<void> {
    this.pararPoll();
    this.sucesso = true;
    this.cd.detectChanges();
    this.auth.recarregar().subscribe({
      next: () => setTimeout(() => void this.modalCtrl.dismiss({ pago: true }), 1400),
      error: () => setTimeout(() => void this.modalCtrl.dismiss({ pago: true }), 1400),
    });
  }

  private pararPoll(): void {
    this.poll?.unsubscribe();
    this.poll = undefined;
  }

  private async aviso(message: string, color = 'dark'): Promise<void> {
    const t = await this.toast.create({ message, duration: 2200, color });
    await t.present();
  }
}
