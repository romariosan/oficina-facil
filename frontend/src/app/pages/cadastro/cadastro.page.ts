import { ChangeDetectorRef, Component, OnDestroy } from '@angular/core';
import { FormBuilder } from '@angular/forms';
import { Router } from '@angular/router';
import { ToastController } from '@ionic/angular';
import { EMPTY, catchError, finalize } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { formatarWhatsapp } from '../../core/placa.util';
import { LIMITE, celularValido, cidadeValida, codigoOtpValido, soDigitos, valCelular, valCidade, valNome } from '../../core/validacao';

@Component({
  selector: 'app-cadastro',
  templateUrl: './cadastro.page.html',
  styleUrls: ['./cadastro.page.scss'],
  standalone: false,
})
export class CadastroPage implements OnDestroy {
  etapa: 'dados' | 'codigo' = 'dados';
  salvando = false;
  tentou = false;
  codigo = '';
  codigoSimulado: string | null = null;
  reenviarEm = 0;
  readonly limite = LIMITE;
  private contador?: ReturnType<typeof setInterval>;

  form = this.fb.group({
    nome: ['', valNome],
    telefoneWhatsapp: ['', valCelular],
    cidade: ['', valCidade],
  });

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router,
    private toast: ToastController,
    private cd: ChangeDetectorRef,
  ) {}

  get codigoOk() {
    return codigoOtpValido(this.codigo);
  }

  erro(ctrl: string) {
    return this.tentou && this.form.get(ctrl)?.invalid;
  }

  ngOnDestroy() {
    clearInterval(this.contador);
  }

  mascaraFone(ev: CustomEvent) {
    const valor = (ev.detail.value as string) ?? '';
    this.form.patchValue({ telefoneWhatsapp: formatarWhatsapp(valor) }, { emitEvent: false });
    this.form.get('telefoneWhatsapp')?.updateValueAndValidity();
  }

  mascaraCodigo(ev: CustomEvent) {
    this.codigo = soDigitos((ev.detail.value as string) ?? '', LIMITE.otp);
  }

  pedirCodigo() {
    this.tentou = true;
    const cidade = this.form.getRawValue().cidade ?? '';
    if (cidade && !cidadeValida(cidade)) return;
    if (this.salvando || this.form.invalid || !celularValido(this.form.getRawValue().telefoneWhatsapp ?? '') || this.reenviarEm > 0) {
      return;
    }
    this.salvando = true;
    const { nome, telefoneWhatsapp } = this.form.getRawValue();
    this.auth
      .solicitarCadastro(nome!.trim(), telefoneWhatsapp!, cidade.trim() || undefined)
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
      .confirmarCadastro(this.form.getRawValue().telefoneWhatsapp!, this.codigo.trim())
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

  voltarDados() {
    this.etapa = 'dados';
    this.codigo = '';
    this.codigoSimulado = null;
    this.tentou = false;
    clearInterval(this.contador);
    this.reenviarEm = 0;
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
