import { ArgumentsHost, Catch, ExceptionFilter, HttpException, Logger } from '@nestjs/common';
import type { Request, Response } from 'express';

const TITLES: Record<number, string> = {
  400: 'Requête invalide',
  401: 'Authentification requise',
  403: 'Accès refusé',
  404: 'Ressource introuvable',
  409: 'Conflit',
  503: 'Service indisponible',
};

/** Erreurs au format Problem Details (RFC 9457), identique à celui des services Spring. */
@Catch()
export class ProblemDetailsFilter implements ExceptionFilter {
  private readonly logger = new Logger(ProblemDetailsFilter.name);

  catch(exception: unknown, host: ArgumentsHost): void {
    const http = host.switchToHttp();
    const request = http.getRequest<Request>();
    const response = http.getResponse<Response>();
    const status = exception instanceof HttpException ? exception.getStatus() : 500;
    if (status === 500) {
      this.logger.error(exception instanceof Error ? exception.stack : String(exception));
    }
    const detail = this.readDetail(exception);
    if (status === 401) {
      response.setHeader('WWW-Authenticate', 'Bearer');
    }
    response
      .status(status)
      .type('application/problem+json')
      .send(
        JSON.stringify({
          type: 'about:blank',
          title: TITLES[status] ?? 'Erreur',
          status,
          detail,
          instance: request.path,
          message: detail,
          timestamp: new Date().toISOString(),
        }),
      );
  }

  private readDetail(exception: unknown): string {
    if (!(exception instanceof HttpException)) {
      return "Une erreur interne s'est produite.";
    }
    const body = exception.getResponse();
    const message = typeof body === 'string' ? body : (body as { message?: string | string[] }).message;
    return Array.isArray(message) ? message.join(' ; ') : (message ?? exception.message);
  }
}
