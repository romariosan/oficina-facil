import { ChangeDetectorRef, Component, OnDestroy } from '@angular/core';
import { Router } from '@angular/router';
import { ToastController } from '@ionic/angular';
import { EMPTY, Subject, catchError, debounceTime, distinctUntilChanged, forkJoin, switchMap } from 'rxjs';
import { Dashboard, OsResumo, StatusOs } from '../core/models';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { OsService } from '../core/os.service';
import { UpgradeGateService } from '../core/upgrade-gate.service';
import { formatarNomePessoa } from '../core/os-texto';
import { formatarPlaca } from '../core/placa.util';

export type FilaOs = 'ABERTAS' | 'COBRAR' | 'PAGAS' | 'TODAS';

@Component({
  selector: 'app-tab1',
  templateUrl: 'tab1.page.html',
  styleUrls: ['tab1.page.scss'],
  standalone: false,
})
export class Tab1Page implements OnDestroy {
  fmtPlaca = formatarPlaca;
  carregando = true;
  buscando = false;
  dashboard?: Dashboard;
  recentes: OsResumo[] = [];
  ordens: OsResumo[] = [];
  busca = '';
  fila: FilaOs = 'ABERTAS';
  private readonly busca$ = new Subject<string>();

  constructor(
    private osService: OsService,
    private auth: AuthService,
    private router: Router,
    private toast: ToastController,
    private upgrade: UpgradeGateService,
    private cd: ChangeDetectorRef,
  ) {
    this.upgrade.liberou$.subscribe(() => this.carregar());
    this.busca$
      .pipe(
        debounceTime(280),
        distinctUntilChanged(),
        switchMap((q) => {
          this.buscando = true;
          this.cd.detectChanges();
          return this.osService.listar(q).pipe(
            catchError((e) => {
              void this.erro(ApiService.erroAmigavel(e).message);
              return EMPTY;
            }),
          );
        }),
      )
      .subscribe((lista) => {
        this.ordens = lista;
        this.buscando = false;
        this.cd.detectChanges();
      });
  }

  ionViewWillEnter() {
    this.carregar();
  }

  ngOnDestroy() {
    this.busca$.complete();
  }

  get filtrando() {
    return this.busca.trim().length > 0;
  }

  get visiveis() {
    const lista = this.ordens;
    if (this.filtrando || this.fila === 'TODAS') return lista;
    if (this.fila === 'COBRAR') return lista.filter((o) => o.status === 'CONCLUIDO');
    if (this.fila === 'PAGAS') return lista.filter((o) => o.status === 'PAGO');
    return lista.filter((o) => o.status !== 'PAGO' && o.status !== 'CONCLUIDO');
  }

  carregar() {
    this.carregando = true;
    forkJoin([this.osService.dashboard(), this.osService.listar(this.busca)])
      .pipe(
        catchError((e) => {
          void this.erro(ApiService.erroAmigavel(e).message);
          return EMPTY;
        }),
      )
      .subscribe({
        next: ([dash, lista]) => {
          this.dashboard = dash;
          if (!this.filtrando) {
            this.recentes = lista.slice(0, 20);
            this.ordens = this.recentes;
          } else {
            this.ordens = lista;
          }
          this.carregando = false;
          this.cd.detectChanges();
        },
        error: () => {
          this.carregando = false;
          this.cd.detectChanges();
        },
      });
  }

  aoBuscar(ev: CustomEvent) {
    this.busca = String(ev.detail.value ?? '');
    const q = this.busca.trim();
    if (!q) {
      this.ordens = this.recentes;
      this.buscando = false;
      this.cd.detectChanges();
      return;
    }
    this.busca$.next(q);
  }

  limparBusca() {
    this.busca = '';
    this.ordens = this.recentes;
    this.buscando = false;
    this.cd.detectChanges();
  }

  mudarFila(fila: FilaOs) {
    this.fila = fila;
    this.cd.detectChanges();
  }

  nome(valor: string) {
    return formatarNomePessoa(valor);
  }

  tituloLista() {
    if (this.filtrando) {
      if (this.buscando) return 'Buscando…';
      return this.visiveis.length === 1 ? '1 OS encontrada' : `${this.visiveis.length} OS encontradas`;
    }
    if (this.fila === 'COBRAR') return 'Pronto para cobrar';
    if (this.fila === 'PAGAS') return 'Pagas neste mês e recentes';
    if (this.fila === 'TODAS') return 'Todas as OS';
    return 'Em aberto';
  }

  vazioFila() {
    if (this.fila === 'COBRAR') return 'Nada para cobrar';
    if (this.fila === 'PAGAS') return 'Nenhuma OS paga ainda';
    return 'Nada em aberto';
  }

  novaOs() {
    void this.router.navigate(['/nova-os']);
  }

  abrir(id: string) {
    void this.router.navigate(['/os', id]);
  }

  sejaPro() {
    void this.upgrade.abrir();
  }

  saudacao(): string {
    return this.auth.oficina()?.nome ?? 'Oficina';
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

  private async erro(msg: string) {
    const t = await this.toast.create({ message: msg, duration: 3000, color: 'danger' });
    await t.present();
  }
}
