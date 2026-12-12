import { Injectable } from '@angular/core';
import { BehaviorSubject, tap } from 'rxjs';
import { ApiService } from './api.service';
import { AuthSession, Oficina, OtpPedido } from './models';

const STORAGE_KEY = 'oficina-facil-auth';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private session$ = new BehaviorSubject<AuthSession | null>(this.readStorage());

  constructor(private api: ApiService) {}

  observar() {
    return this.session$.asObservable();
  }

  sessaoAtual(): AuthSession | null {
    return this.session$.value;
  }

  token(): string | null {
    return this.session$.value?.token ?? null;
  }

  oficina(): Oficina | null {
    return this.session$.value?.oficina ?? null;
  }

  logado(): boolean {
    return !!this.session$.value?.token;
  }

  registrar(body: Record<string, unknown>) {
    return this.api.post<AuthSession>('/api/auth/register', body).pipe(
      tap((s) => this.persist(s)),
    );
  }

  login(email: string, senha: string) {
    return this.api.post<AuthSession>('/api/auth/login', { email, senha }).pipe(
      tap((s) => this.persist(s)),
    );
  }

  solicitarLogin(whatsapp: string) {
    return this.api.post<OtpPedido>('/api/auth/otp/solicitar', { whatsapp });
  }

  verificarLogin(whatsapp: string, codigo: string) {
    return this.api.post<AuthSession>('/api/auth/otp/verificar', { whatsapp, codigo }).pipe(
      tap((s) => this.persist(s)),
    );
  }

  solicitarCadastro(nome: string, whatsapp: string, cidade?: string) {
    return this.api.post<OtpPedido>('/api/auth/cadastro/solicitar', { nome, whatsapp, cidade });
  }

  confirmarCadastro(whatsapp: string, codigo: string) {
    return this.api.post<AuthSession>('/api/auth/cadastro/confirmar', { whatsapp, codigo }).pipe(
      tap((s) => this.persist(s)),
    );
  }

  sair() {
    localStorage.removeItem(STORAGE_KEY);
    this.session$.next(null);
  }

  apiMe() {
    return this.api.get<Oficina>('/api/auth/me');
  }

  atualizarOficina(oficina: Oficina) {
    const atual = this.session$.value;
    if (!atual) return;
    this.persist({ ...atual, oficina });
  }

  recarregar() {
    return this.api.get<Oficina>('/api/auth/me').pipe(tap((oficina) => this.atualizarOficina(oficina)));
  }

  salvarChavePix(chavePix: string) {
    return this.api.patch<Oficina>('/api/auth/me', { chavePix }).pipe(tap((oficina) => this.atualizarOficina(oficina)));
  }

  enviarLogo(file: Blob) {
    return this.api.upload<Oficina>('/api/auth/me/logo', file).pipe(tap((oficina) => this.atualizarOficina(oficina)));
  }

  private persist(session: AuthSession) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.session$.next(session);
  }

  private readStorage(): AuthSession | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as AuthSession;
    } catch {
      return null;
    }
  }
}