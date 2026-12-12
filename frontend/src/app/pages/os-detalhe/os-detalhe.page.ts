import { ChangeDetectorRef, Component } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Camera, CameraResultType, CameraSource } from '@capacitor/camera';
import { ActionSheetController, AlertController, ToastController } from '@ionic/angular';
import { EMPTY, catchError, finalize, firstValueFrom } from 'rxjs';
import { ItemOs, OsDetalhe, StatusOs, TipoItemOs } from '../../core/models';
import { ApiService } from '../../core/api.service';
import { urlMidia } from '../../core/midia.util';
import { comprimirImagem } from '../../core/image-compress.util';
import { formatarNomePessoa, moedaBr, textoOrcamentoWhatsapp } from '../../core/os-texto';
import { digitosWhatsapp, formatarPlaca, formatarWhatsapp } from '../../core/placa.util';
import { AuthService } from '../../core/auth.service';
import { OsService } from '../../core/os.service';
import { PdfOsService } from '../../core/pdf-os.service';
import { UpgradeGateService } from '../../core/upgrade-gate.service';

@Component({
  selector: 'app-os-detalhe',
  templateUrl: './os-detalhe.page.html',
  styleUrls: ['./os-detalhe.page.scss'],
  standalone: false,
})
export class OsDetalhePage {
  fmtPlaca = formatarPlaca;
  urlFoto = urlMidia;
  carregando = true;
  salvando = false;
  os?: OsDetalhe;
  rascunho: ItemOs[] = [];
  readonly passos: StatusOs[] = ['ORCAMENTO', 'APROVADO', 'EM_SERVICO', 'CONCLUIDO', 'PAGO'];

  constructor(
    private route: ActivatedRoute,
    private osService: OsService,
    private auth: AuthService,
    private pdf: PdfOsService,
    private toast: ToastController,
    private alert: AlertController,
    private sheet: ActionSheetController,
    private upgrade: UpgradeGateService,
    private cd: ChangeDetectorRef,
  ) {}

  get pago() {
    return this.os?.status === 'PAGO';
  }

  ionViewWillEnter() {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) return;
    this.carregando = true;
    this.osService
      .detalhe(id)
      .pipe(
        catchError((e) => {
          void this.msg(ApiService.erroAmigavel(e).message, 'danger');
          return EMPTY;
        }),
      )
      .subscribe({
        next: (d) => {
          this.aplicar(d);
          this.carregando = false;
          this.cd.detectChanges();
        },
        error: () => {
          this.carregando = false;
          this.cd.detectChanges();
        },
      });
  }

  nomeCliente() {
    return formatarNomePessoa(this.os?.clienteNome ?? '');
  }

  modelo() {
    const m = this.os?.modelo?.trim();
    if (!m) return 'Modelo não informado';
    return m.charAt(0).toUpperCase() + m.slice(1);
  }

  proximoStatus(): StatusOs | null {
    if (!this.os) return null;
    const i = this.passos.indexOf(this.os.status);
    if (i < 0 || i >= this.passos.length - 1) return null;
    return this.passos[i + 1];
  }

  pdfOrcamento() {
    const oficina = this.auth.oficina();
    if (!oficina || !this.os) return;
    this.pdf.gerar(oficina, this.os);
  }

  whatsappOrcamento() {
    if (!this.os) return;
    this.abrirZap(textoOrcamentoWhatsapp(this.os, this.auth.oficina()?.chavePix));
  }

  whatsappCliente() {
    if (!this.os) return;
    this.abrirZap(`Olá ${this.nomeCliente()}! Sobre o ${formatarPlaca(this.os.placa)}, podemos falar?`);
  }

  ligar() {
    const d = digitosWhatsapp(this.os?.clienteWhatsapp ?? '');
    if (d.length < 10) return;
    window.open(`tel:+55${d}`, '_system');
  }

  fone(valor?: string): string {
    return formatarWhatsapp(valor ?? '');
  }

  rotulo(status: StatusOs): string {
    const nomes: Record<StatusOs, string> = {
      ORCAMENTO: 'Orçamento',
      APROVADO: 'Aprovado',
      EM_SERVICO: 'Em serviço',
      CONCLUIDO: 'Concluído',
      PAGO: 'Pago',
    };
    return nomes[status];
  }

  avancar() {
    const proximo = this.proximoStatus();
    if (!proximo || proximo === 'PAGO') return;
    this.mudarStatus(proximo);
  }

  async corrigirStatus() {
    if (!this.os) return;
    const sheet = await this.sheet.create({
      header: 'Status da OS',
      buttons: [
        ...this.passos.map((s) => ({
          text: this.rotulo(s),
          handler: () => {
            if (s === 'PAGO') void this.marcarPago();
            else this.mudarStatus(s);
          },
        })),
        { text: 'Cancelar', role: 'cancel' },
      ],
    });
    await sheet.present();
  }

  mudarStatus(status: StatusOs) {
    if (this.salvando || !this.os || this.os.status === status) return;
    this.salvando = true;
    this.osService
      .atualizar(this.os.id, { status })
      .pipe(
        finalize(() => {
          this.salvando = false;
          this.cd.detectChanges();
        }),
      )
      .subscribe({
        next: (d) => this.aplicar(d),
        error: (e) => void this.msg(ApiService.erroAmigavel(e).message, 'danger'),
      });
  }

  async marcarPago() {
    if (this.salvando || !this.os) return;
    const alerta = await this.alert.create({
      header: 'Marcar como pago?',
      message: `Confirma que recebeu ${moedaBr(this.os.valorTotal)}?`,
      buttons: [
        { text: 'Ainda não', role: 'cancel' },
        {
          text: 'Recebi',
          handler: () => this.confirmarPago(),
        },
      ],
    });
    await alerta.present();
  }

  adicionarItem() {
    this.rascunho.push({
      tipo: 'SERVICO' as TipoItemOs,
      descricao: '',
      quantidade: 1,
      valorUnitario: 0,
    });
    this.cd.detectChanges();
  }

  removerItem(i: number) {
    if (this.rascunho.length <= 1) return;
    this.rascunho.splice(i, 1);
    this.salvarItens();
  }

  salvarItens() {
    if (this.pago || this.salvando || !this.os) return;
    const itens = this.rascunho.map((i) => ({
      tipo: i.tipo || ('SERVICO' as TipoItemOs),
      descricao: (i.descricao ?? '').trim(),
      quantidade: Number(i.quantidade) || 0,
      valorUnitario: Number(i.valorUnitario) || 0,
    }));
    const preenchidos = itens.filter((i) => i.descricao.length >= 2);
    if (!preenchidos.length || preenchidos.some((i) => i.quantidade <= 0 || i.valorUnitario <= 0)) return;
    this.salvando = true;
    this.osService
      .atualizar(this.os.id, { itens: preenchidos })
      .pipe(
        finalize(() => {
          this.salvando = false;
          this.cd.detectChanges();
        }),
      )
      .subscribe({
        next: (d) => this.aplicar(d),
        error: (e) => void this.msg(ApiService.erroAmigavel(e).message, 'danger'),
      });
  }

  async adicionarFoto() {
    if (!this.os || this.pago) return;
    try {
      const img = await Camera.getPhoto({
        quality: 70,
        resultType: CameraResultType.Uri,
        source: CameraSource.Camera,
      });
      if (!img.webPath) return;
      const resp = await fetch(img.webPath);
      const blob = await comprimirImagem(await resp.blob());
      this.salvando = true;
      this.cd.detectChanges();
      await firstValueFrom(this.osService.enviarFoto(this.os.id, blob));
      const d = await firstValueFrom(this.osService.detalhe(this.os.id));
      this.aplicar(d);
      void this.msg('Foto adicionada', 'success');
    } catch (e) {
      const err = ApiService.erroAmigavel(e);
      if (err.codigo === 'RECURSO_EXCLUSIVO_PRO' || err.codigo === 'LIMITE_PLANO_GRATIS') {
        await this.upgrade.abrir();
      } else if (!/cancel/i.test(String(e))) {
        void this.msg(err.message, 'danger');
      }
    } finally {
      this.salvando = false;
      this.cd.detectChanges();
    }
  }

  private confirmarPago() {
    if (!this.os) return;
    this.salvando = true;
    this.osService
      .atualizar(this.os.id, { status: 'PAGO' as StatusOs })
      .pipe(
        finalize(() => {
          this.salvando = false;
          this.cd.detectChanges();
        }),
      )
      .subscribe({
        next: (d) => {
          this.aplicar(d);
          void this.msg('Marcado como pago', 'success');
        },
        error: (e) => void this.msg(ApiService.erroAmigavel(e).message, 'danger'),
      });
  }

  private aplicar(d: OsDetalhe) {
    this.os = d;
    this.rascunho = d.itens.map((i) => ({ ...i }));
  }

  private abrirZap(texto: string) {
    const d = digitosWhatsapp(this.os?.clienteWhatsapp ?? '');
    if (d.length < 10) return;
    window.open(`https://wa.me/55${d}?text=${encodeURIComponent(texto)}`, '_system');
  }

  private async msg(texto: string, color: string) {
    const t = await this.toast.create({ message: texto, duration: 2500, color });
    await t.present();
  }
}
