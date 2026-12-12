import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { ApiError } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private http: HttpClient) {}

  get<T>(path: string): Observable<T> {
    return this.http.get<T>(`${environment.apiUrl}${path}`);
  }

  post<T>(path: string, body: unknown): Observable<T> {
    return this.http.post<T>(`${environment.apiUrl}${path}`, body);
  }

  put<T>(path: string, body: unknown): Observable<T> {
    return this.http.put<T>(`${environment.apiUrl}${path}`, body);
  }

  patch<T>(path: string, body?: unknown): Observable<T> {
    return this.http.patch<T>(`${environment.apiUrl}${path}`, body ?? {});
  }

  delete<T>(path: string): Observable<T> {
    return this.http.delete<T>(`${environment.apiUrl}${path}`);
  }

  upload<T>(path: string, file: Blob, field = 'file'): Observable<T> {
    const form = new FormData();
    form.append(field, file, 'foto.jpg');
    return this.http.post<T>(`${environment.apiUrl}${path}`, form);
  }

  static erroAmigavel(err: unknown): ApiError {
    if (err instanceof HttpErrorResponse) {
      const body = err.error as ApiError | undefined;
      if (body?.message) return body;
      if (err.status === 0) {
        return { message: 'Sem conexão. Verifique o 4G/Wi‑Fi e tente de novo.' };
      }
    }
    return { message: 'Algo deu errado. Tente novamente.' };
  }

  rethrow(err: unknown) {
    return throwError(() => ApiService.erroAmigavel(err));
  }
}