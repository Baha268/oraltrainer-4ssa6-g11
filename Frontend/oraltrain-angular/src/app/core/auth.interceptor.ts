import { HttpInterceptorFn } from '@angular/common/http';
import { Injector, inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { SessionService } from './session.service';

/** Ajoute le JWT aux appels vers la Gateway, et seulement à ceux-là. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(`${environment.gatewayUrl}/`)) {
    return next(request);
  }
  const session = inject(Injector).get(SessionService);
  return from(session.token()).pipe(
    switchMap((token) => next(token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request)),
  );
};
