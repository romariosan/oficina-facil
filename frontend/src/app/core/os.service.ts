import { Injectable } from '@angular/core';
import { catchError } from 'rxjs';
import { ApiService } from './api.service';
import { Dashboard, OsDetalhe, OsResumo, VeiculoPlaca } from './models';

@Injectable({ providedIn: 'root' })
export class OsService {
  constructor(private api: ApiService) {}

  dashboard() {
    return this.api.get<Dashboard>('/api/dashboard');
  }

  listar(q?: string) {
    const query = q?.trim() ? `?q=${encodeURIComponent(q.trim())}` : '';
    return this.api.get<OsResumo[]>(`/api/os${query}`);
  }

  retornos() {
    return this.api.get<OsResumo[]>('/api/os/retornos');
  }

  detalhe(id: string) {
    return this.api.get<OsDetalhe>(`/api/os/${id}`);
  }

  criar(body: unknown) {
    return this.api.post<OsDetalhe>('/api/os', body).pipe(catchError((e) => this.api.rethrow(e)));
  }

  atualizar(id: string, body: unknown) {
    return this.api.put<OsDetalhe>(`/api/os/${id}`, body).pipe(catchError((e) => this.api.rethrow(e)));
  }

  lembreteEnviado(id: string) {
    return this.api.patch<void>(`/api/os/${id}/lembrete-enviado`);
  }

  buscarPlaca(placa: string) {
    return this.api.get<VeiculoPlaca>(`/api/veiculos/por-placa/${encodeURIComponent(placa)}`);
  }

  enviarFoto(osId: string, file: Blob) {
    return this.api.upload(`/api/os/${osId}/fotos`, file);
  }
}