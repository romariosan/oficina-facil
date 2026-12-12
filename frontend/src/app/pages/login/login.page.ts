import { ChangeDetectorRef, Component, OnDestroy } from '@angular/core';
import { Router } from '@angular/router';
import { ToastController } from '@ionic/angular';
import { EMPTY, catchError, finalize } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { formatarWhatsapp } from '../../core/placa.util';
import { LIMITE, celularValido, codigoOtpValido, soDigitos } from '../../core/validacao';

@Component({
  selector: 'app-login',
  templateUrl: './login.page.html',
  styleUrls: ['./login.page.scss'],
  standalone: false,
})
export class LoginPage implements OnDestroy {
  etapa: 'telefone' | 'codigo' = 'telefone';
  whatsapp = '';
  codigo = '';
  codigoSimulado: string | null = null;
  salvando = false;
  tentou = false;
  reenviarEm = 0;
  readonly limite = LIMITE;
  private contador?: ReturnType<typeof setInterval>;

  constructor(
    private auth: AuthService,
    private router: Router,
    private toast: ToastController,
    private cd: ChangeDetectorRef,
  ) {}

  get whatsappOk() {
    return celularValido(this.whatsapp);
  }

  get codigoOk() {
    return codigoOtpValido(this.codigo);
  }

  ngOnDestroy() {
    clearInterval(this.contador);
  }

  mascaraFone(ev: CustomEvent) {
    this.whatsapp = formatarWhatsapp((ev.detail.value as string) ?? '');
  }

  mascaraCodigo(ev: CustomEvent) {
    this.codigo = soDigitos((ev.detail.value as string) ?? '', LIMITE.otp);
  }

  pedirCodigo() {
    this.tentou = true;
    if (this.salvando || !this.whatsappOk || this.reenviarEm > 0) return;
    this.salvando = true;
    this.auth
      .solicitarLogin(this.whatsapp)
      .pipe(
        catchError((e) => {
          void this.msg(ApiService.erroAmigavel(e).message, 'danger');
          return EMPTY;
        }),
        finalize(() => {
          this.salvando = false;
          this.cd.detectChanges();
        }),
      )
      .subscribe((res) => {
        this.etapa = 'codigo';
        this.tentou = false;
        this.codigo = '';
        this.codigoSimulado = res.codigoSimulado ?? null;
        this.iniciarContador(res.reenviarEmSegundos);
        void this.msg('Enviamos o código de 6 dígitos para o seu WhatsApp.', 'success');
        this.cd.detectChanges();
      });
  }

  confirmar() {
    this.tentou = true;
    if (this.salvando || !this.codigoOk) return;
    this.salvando = true;
    this.auth
      .verificarLogin(this.whatsapp, this.codigo.trim())
      .pipe(
        catchError((e) => {
          void this.msg(ApiService.erroAmigavel(e).message, 'danger');
          return EMPTY;
        }),
        finalize(() => {
          this.salvando = false;
          this.cd.detectChanges();
        }),
      )
      .subscribe(() => void this.router.navigateByUrl('/tabs/inicio', { replaceUrl: true }));
  }

  voltarTelefone() {
    this.etapa = 'telefone';
    this.codigo = '';
    this.codigoSimulado = null;
    this.tentou = false;
    clearInterval(this.contador);
    this.reenviarEm = 0;
  }

  irCadastro() {
    void this.router.navigate(['/cadastro']);
  }

  private iniciarContador(segundos: number) {
    clearInterval(this.contador);
    this.reenviarEm = segundos;
    this.contador = setInterval(() => {
      this.reenviarEm = Math.max(0, this.reenviarEm - 1);
      if (this.reenviarEm === 0) clearInterval(this.contador);
      this.cd.detectChanges();
    }, 1000);
  }

  private async msg(texto: string, color: 'danger' | 'success' | 'warning') {
    const t = await this.toast.create({ message: texto, duration: 2800, color });
    await t.present();
  }
}
