import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Guard: só deixa abrir as telas internas se o usuário estiver logado. */
export const exigeLogin: CanActivateFn = async () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return (await auth.estaLogado()) ? true : router.createUrlTree(['/login']);
};

/** Guard da tela de login: quem já está logado vai direto para o início. */
export const somenteDeslogado: CanActivateFn = async () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return (await auth.estaLogado()) ? router.createUrlTree(['/inicio']) : true;
};

/**
 * Interceptor: se qualquer chamada à API responder 401 (JWT vencido ou logout em
 * outra aba), volta para a tela de login.
 */
export const interceptor401: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  return next(req).pipe(
    catchError((erro) => {
      const ehLogin = req.url.startsWith('/api/auth/');
      if (erro instanceof HttpErrorResponse && erro.status === 401 && !ehLogin) {
        auth.sessaoEncerrada();
      }
      return throwError(() => erro);
    }),
  );
};
