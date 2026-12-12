import { ChangeDetectorRef, Component, ElementRef, ViewChild } from '@angular/core';
import { Router } from '@angular/router';
import { Camera, CameraResultType, CameraSource } from '@capacitor/camera';
import { ToastController } from '@ionic/angular';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AssinaturaService } from '../core/assinatura.service';
import { AuthService } from '../core/auth.service';
import { comprimirImagem } from '../core/image-compress.util';
import { urlMidia } from '../core/midia.util';
import { formatarWhatsapp } from '../core/placa.util';
import { UpgradeGateService } from '../core/upgrade-gate.service';
import { LIMITE, chavePixValida, emailValido, nomeValido, senhaValida } from '../core/validacao';

@Component({
  selector: 'app-tab3',
  templateUrl: 'tab3.page.html',
  styleUrls: ['tab3.page.scss'],
  standalone: false,
})
export class Tab3Page {
  equipe: { id: string; nome: string; email: string; ativo: boolean }[] = [];
  nome = '';
  email = '';
  senha = '';
  chavePix = '';
  convidando = false;
  salvandoPix = false;
  salvandoLogo = false;
  tentouEquipe = false;
  tentouPix = false;
  readonly limite = LIMITE;
  @ViewChild('arquivoLogo') arquivoLogo?: ElementRef<HTMLInputElement>;

  constructor(
    private auth: AuthService,
    private router: Router,
    private assinaturas: AssinaturaService,
    private upgrade: UpgradeGateService,
    private toast: ToastController,
    private cd: ChangeDetectorRef,
  ) {
    this.upgrade.liberou$.subscribe(() => this.cd.detectChanges());
  }

  ionViewWillEnter() {
    this.chavePix = this.oficina()?.chavePix ?? '';
    if (this.oficina()?.plano === 'EQUIPE') {
      this.assinaturas.equipe().subscribe((lista) => {
        this.equipe = lista.filter((m) => m.ativo);
        this.cd.detectChanges();
      });
    }
  }

  sejaPro() {
    void this.upgrade.abrir();
  }

  nomeOk() {
    return nomeValido(this.nome);
  }

  emailOk() {
    return emailValido(this.email);
  }

  senhaOk() {
    return senhaValida(this.senha);
  }

  pixOk() {
    return chavePixValida(this.chavePix);
  }

  async convidar() {
    this.tentouEquipe = true;
    if (this.convidando || !this.nomeOk() || !this.emailOk() || !this.senhaOk()) return;
    this.convidando = true;
    try {
      await firstValueFrom(this.assinaturas.convidar({ nome: this.nome, email: this.email, senha: this.senha }));
      this.nome = '';
      this.email = '';
      this.senha = '';
      this.tentouEquipe = false;
      this.ionViewWillEnter();
    } catch {
      const t = await this.toast.create({ message: 'Não foi possível adicionar o usuário.', duration: 2500, color: 'danger' });
      await t.present();
    } finally {
      this.convidando = false;
    }
  }

  async remover(id: string) {
    await firstValueFrom(this.assinaturas.remover(id));
    this.ionViewWillEnter();
  }

  oficina() {
    return this.auth.oficina();
  }

  whatsappOficina() {
    const formatado = formatarWhatsapp(this.oficina()?.telefoneWhatsapp ?? '');
    return formatado || '—';
  }

  urlLogo() {
    return urlMidia(this.oficina()?.logoUrl);
  }

  textoLogo() {
    if (this.salvandoLogo) return 'Enviando…';
    return this.urlLogo() ? 'Trocar logo' : 'Adicionar logo';
  }

  async escolherLogo() {
    if (this.oficina()?.plano === 'GRATIS') {
      await this.upgrade.abrir();
      return;
    }
    try {
      const img = await Camera.getPhoto({
        quality: 80,
        resultType: CameraResultType.Uri,
        source: CameraSource.Photos,
      });
      if (!img.webPath) return;
      const resp = await fetch(img.webPath);
      await this.enviarLogo(await resp.blob());
    } catch (err) {
      if (/cancel/i.test(String(err))) return;
      this.arquivoLogo?.nativeElement.click();
    }
  }

  async arquivoSelecionado(ev: Event) {
    const file = (ev.target as HTMLInputElement).files?.[0];
    (ev.target as HTMLInputElement).value = '';
    if (file) await this.enviarLogo(file);
  }

  private async enviarLogo(file: Blob) {
    if (this.salvandoLogo) return;
    this.salvandoLogo = true;
    this.cd.detectChanges();
    try {
      const blob = await comprimirImagem(file, 800, 0.82);
      await firstValueFrom(this.auth.enviarLogo(blob));
      const t = await this.toast.create({
        message: 'Logo salva. Ela entra no PDF do orçamento.',
        duration: 2200,
        color: 'success',
      });
      await t.present();
    } catch (e) {
      const err = ApiService.erroAmigavel(e);
      if (err.codigo === 'RECURSO_EXCLUSIVO_PRO' || err.codigo === 'LIMITE_PLANO_GRATIS') {
        await this.upgrade.abrir();
      } else {
        const t = await this.toast.create({
          message: err.message,
          duration: 2500,
          color: 'danger',
        });
        await t.present();
      }
    } finally {
      this.salvandoLogo = false;
      this.cd.detectChanges();
    }
  }

  async salvarPix() {
    this.tentouPix = true;
    if (this.salvandoPix || !this.pixOk()) return;
    this.salvandoPix = true;
    try {
      await firstValueFrom(this.auth.salvarChavePix(this.chavePix.trim()));
      const t = await this.toast.create({ message: 'Chave Pix salva. Ela entra no PDF do orçamento.', duration: 2200, color: 'success' });
      await t.present();
      this.cd.detectChanges();
    } catch {
      const t = await this.toast.create({ message: 'Não foi possível salvar a chave Pix.', duration: 2500, color: 'danger' });
      await t.present();
    } finally {
      this.salvandoPix = false;
      this.cd.detectChanges();
    }
  }

  sair() {
    this.auth.sair();
    void this.router.navigateByUrl('/login', { replaceUrl: true });
  }
}