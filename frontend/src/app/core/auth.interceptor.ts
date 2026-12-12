import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injector, inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { UpgradeGateService } from './upgrade-gate.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const injector = inject(Injector);
  const token = auth.token();
  const rotaPublica = [
    '/api/auth/login',
    '/api/auth/register',
    '/api/auth/otp/',
    '/api/auth/cadastro/',
  ].some((path) => req.url.includes(path));
  const autenticada = !!token && !rotaPublica;
  const chamada = autenticada
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;
  return next(chamada).pipe(
    catchError((err: HttpErrorResponse) => {
      const codigo = typeof err.error === 'object' && err.error ? err.error.codigo : undefined;
      if (err.status === 402 && (codigo === 'LIMITE_PLANO_GRATIS' || codigo === 'RECURSO_EXCLUSIVO_PRO')) {
        void injector.get(UpgradeGateService).abrir();
      }
      return throwError(() => err);
    }),
  );
};
