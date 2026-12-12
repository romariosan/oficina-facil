import { ChangeDetectorRef, Component } from '@angular/core';
import { Router } from '@angular/router';
import { ToastController } from '@ionic/angular';
import { EMPTY, catchError } from 'rxjs';
import { OsResumo } from '../core/models';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { OsService } from '../core/os.service';
import { UpgradeGateService } from '../core/upgrade-gate.service';
import { formatarNomePessoa, textoRetornoWhatsapp } from '../core/os-texto';
import { formatarPlaca } from '../core/placa.util';

@Component({
  selector: 'app-tab2',
  templateUrl: 'tab2.page.html',
  styleUrls: ['tab2.page.scss'],
  standalone: false,
})
export class Tab2Page {
  fmtPlaca = formatarPlaca;
  carregando = true;
  itens: OsResumo[] = [];
  enviandoId: string | null = null;

  constructor(
    private osService: OsService,
    private router: Router,
    private toast: ToastController,
    private auth: AuthService,
    private upgradeGate: UpgradeGateService,
    private cd: ChangeDetectorRef,
  ) {
    this.upgradeGate.liberou$.subscribe(() => this.carregar());
  }

  get bloqueado() {
    const oficina = this.auth.oficina();
    if (!oficina) return false;
    if (oficina.retornosLiberados === false) return true;
    if (oficina.retornosLiberados === true) return false;
    return oficina.plano === 'GRATIS';
  }

  ionViewWillEnter() {
    this.carregar();
  }

  upgrade() {
    void this.upgradeGate.abrir();
  }

  carregar() {
    if (this.bloqueado) {
      this.carregando = false;
      this.itens = [];
      this.cd.detectChanges();
      return;
    }
    this.carregando = true;
    this.osService
      .retornos()
      .pipe(
        catchError((e) => {
          void this.msg(ApiService.erroAmigavel(e).message, 'danger');
          return EMPTY;
        }),
      )
      .subscribe({
        next: (lista) => {
          this.itens = lista;
          this.carregando = false;
          this.cd.detectChanges();
        },
        error: () => {
          this.carregando = false;
          this.cd.detectChanges();
        },
      });
  }

  abrir(id: string) {
    void this.router.navigate(['/os', id]);
  }

  nome(valor: string) {
    return formatarNomePessoa(valor);
  }

  whatsapp(os: OsResumo) {
    if (this.enviandoId) return;
    this.enviandoId = os.id;
    const fone = os.clienteWhatsapp.replace(/\D/g, '').replace(/^55/, '');
    window.open(`https://wa.me/55${fone}?text=${encodeURIComponent(textoRetornoWhatsapp(os))}`, '_system');
    this.osService.lembreteEnviado(os.id).subscribe({
      next: () => {
        os.lembreteEnviado = true;
        void this.msg('Lembrete enviado no WhatsApp', 'success');
        this.enviandoId = null;
      },
      error: () => {
        this.enviandoId = null;
      },
    });
  }

  private async msg(texto: string, color: string) {
    const t = await this.toast.create({ message: texto, duration: 2500, color });
    await t.present();
  }
}