import { Component } from '@angular/core';
import { FormArray, FormBuilder, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Camera, CameraResultType, CameraSource } from '@capacitor/camera';
import { ToastController } from '@ionic/angular';
import { catchError, debounceTime, distinctUntilChanged, filter, finalize, firstValueFrom, of, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { TipoItemOs } from '../../core/models';
import { formatarPlaca, formatarWhatsapp, normalizarPlaca } from '../../core/placa.util';
import { OsService } from '../../core/os.service';
import { AuthService } from '../../core/auth.service';
import { UpgradeGateService } from '../../core/upgrade-gate.service';
import { comprimirImagem } from '../../core/image-compress.util';
import { LIMITE, soDigitos, valCelular, valItem, valKm, valModelo, valNome, valPlaca, valQtd, valValor } from '../../core/validacao';

const SERVICOS_RAPIDOS = ['Troca de óleo', 'Alinhamento', 'Balanceamento', 'Revisão', 'Higienização'];

@Component({
  selector: 'app-nova-os',
  templateUrl: './nova-os.page.html',
  styleUrls: ['./nova-os.page.scss'],
  standalone: false,
})
export class NovaOsPage {
  salvando = false;
  tentou = false;
  historicoBadge = false;
  historicoQtd = 0;
  retornoMes: number | null = null;
  servicosRapidos = SERVICOS_RAPIDOS;
  fotosPendentes: Blob[] = [];
  readonly limite = LIMITE;

  form = this.fb.group({
    clienteNome: ['', valNome],
    clienteWhatsapp: ['', valCelular],
    placa: ['', valPlaca],
    modelo: ['', valModelo],
    kmAtual: [null as number | null, valKm],
    descricaoProblema: ['', [Validators.maxLength(LIMITE.problema)]],
    dataRetornoPrevisto: [''],
    motivoRetorno: ['', [Validators.maxLength(LIMITE.motivo)]],
    itens: this.fb.array([this.itemVazio()]),
  });

  constructor(
    private fb: FormBuilder,
    private osService: OsService,
    private router: Router,
    private toast: ToastController,
    private auth: AuthService,
    private upgrade: UpgradeGateService,
  ) {
    this.form
      .get('placa')!
      .valueChanges.pipe(
        debounceTime(400),
        distinctUntilChanged(),
        filter((p) => normalizarPlaca(p ?? '').length >= 7),
        switchMap((p) => this.osService.buscarPlaca(normalizarPlaca(p!)).pipe(catchError(() => of(null)))),
      )
      .subscribe((v) => {
        if (!v || Array.isArray(v)) return;
        this.historicoQtd = v.historico?.length ?? 0;
        this.historicoBadge = this.historicoQtd > 0;
        this.form.patchValue({
          clienteNome: v.clienteNome,
          clienteWhatsapp: formatarWhatsapp(v.clienteWhatsapp),
          modelo: v.modelo ?? '',
          kmAtual: v.kmAtual ?? null,
        });
      });
  }

  get itens(): FormArray {
    return this.form.get('itens') as FormArray;
  }

  get totalEstimado(): number {
    return this.itens.controls.reduce((soma, item) => {
      const qtd = Number(item.get('quantidade')?.value || 0);
      const valor = Number(item.get('valorUnitario')?.value || 0);
      return soma + qtd * valor;
    }, 0);
  }

  itemVazio() {
    return this.fb.group({
      tipo: ['SERVICO' as TipoItemOs, Validators.required],
      descricao: ['', valItem],
      quantidade: [1, valQtd],
      valorUnitario: [null as number | null, valValor],
    });
  }

  erro(ctrl: string) {
    return this.tentou && !!this.form.get(ctrl)?.invalid;
  }

  erroItem(i: number, ctrl: string) {
    return this.tentou && !!this.itens.at(i).get(ctrl)?.invalid;
  }

  mascaraPlaca(ev: CustomEvent) {
    const formatada = formatarPlaca((ev.detail.value as string) ?? '');
    this.form.patchValue({ placa: formatada }, { emitEvent: false });
    this.form.get('placa')?.updateValueAndValidity({ emitEvent: false });
    (ev.target as HTMLIonInputElement).value = formatada;
  }

  mascaraFone(ev: CustomEvent) {
    const v = (ev.detail.value as string) ?? '';
    this.form.patchValue({ clienteWhatsapp: formatarWhatsapp(v) }, { emitEvent: false });
    this.form.get('clienteWhatsapp')?.updateValueAndValidity();
  }

  mascaraKm(ev: CustomEvent) {
    const n = soDigitos((ev.detail.value as string) ?? '', 7);
    this.form.patchValue({ kmAtual: n ? Number(n) : null }, { emitEvent: false });
  }

  chipServico(nome: string) {
    const ultimo = this.itens.at(this.itens.length - 1);
    if (!ultimo.get('descricao')?.value) {
      ultimo.patchValue({ descricao: nome, tipo: 'SERVICO' });
    } else {
      const item = this.itemVazio();
      item.patchValue({ descricao: nome, tipo: 'SERVICO' });
      this.itens.push(item);
    }
  }

  chipRetorno(meses: number | null) {
    this.retornoMes = meses;
    if (meses === null) {
      this.form.patchValue({ dataRetornoPrevisto: '', motivoRetorno: '' });
      return;
    }
    const d = new Date();
    d.setMonth(d.getMonth() + meses);
    const iso = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
    this.form.patchValue({
      dataRetornoPrevisto: iso,
      motivoRetorno: meses === 3 ? 'Revisão 3 meses' : meses === 6 ? 'Revisão 6 meses' : 'Revisão anual',
    });
  }

  adicionarItem() {
    this.itens.push(this.itemVazio());
  }

  removerItem(i: number) {
    if (this.itens.length <= 1) return;
    this.itens.removeAt(i);
  }

  async foto() {
    const oficina = this.auth.oficina();
    const limite = oficina?.plano === 'GRATIS' ? (oficina.limiteFotosPorOs ?? 2) : null;
    if (limite != null && this.fotosPendentes.length >= limite) {
      await this.upgrade.abrir();
      return;
    }
    try {
      const img = await Camera.getPhoto({ quality: 70, resultType: CameraResultType.Uri, source: CameraSource.Camera });
      if (!img.webPath) return;
      const resp = await fetch(img.webPath);
      const blob = await comprimirImagem(await resp.blob());
      this.fotosPendentes.push(blob);
      void this.msg('Foto adicionada (será enviada ao salvar)', 'success');
    } catch {
      /* usuário cancelou a câmera */
    }
  }

  salvar() {
    this.tentou = true;
    if (this.salvando || this.form.invalid) {
      void this.msg('Confira os campos em vermelho.', 'danger');
      return;
    }
    this.salvando = true;
    const raw = this.form.getRawValue();
    const body = {
      ...raw,
      placa: normalizarPlaca(raw.placa ?? ''),
      kmAtual: raw.kmAtual ?? undefined,
      dataRetornoPrevisto: raw.dataRetornoPrevisto || null,
      motivoRetorno: raw.motivoRetorno || null,
      itens: raw.itens,
    };

    this.osService
      .criar(body)
      .pipe(
        finalize(() => (this.salvando = false)),
        catchError(async (e) => {
          const err = ApiService.erroAmigavel(e);
          if (err.codigo === 'LIMITE_PLANO_GRATIS' || err.codigo === 'RECURSO_EXCLUSIVO_PRO') {
            await this.upgrade.abrir();
          } else {
            await this.msg(err.message, 'danger');
          }
          throw e;
        }),
      )
      .subscribe(async (os) => {
        for (const f of this.fotosPendentes) {
          try {
            await firstValueFrom(this.osService.enviarFoto(os.id, f));
          } catch {
            /* ignora falha individual de foto */
          }
        }
        await this.msg('OS criada!', 'success');
        void this.router.navigate(['/os', os.id], { replaceUrl: true });
      });
  }

  private async msg(texto: string, color: string) {
    const t = await this.toast.create({ message: texto, duration: 2800, color });
    await t.present();
  }
}